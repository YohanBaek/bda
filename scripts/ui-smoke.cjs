// Optional local browser QA. Requires an installed Playwright module and Chrome/Chromium.
// Uses fresh synthetic DB/accounts under build/qa; never touches data/bda or a real system.
const {spawn, spawnSync} = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const root = path.resolve(__dirname, '..');
const {chromium} = require(process.env.BDA_QA_PLAYWRIGHT_PATH || 'playwright');
const output = path.join(root, 'build', 'qa', `smoke-${Date.now()}`);
fs.mkdirSync(output, {recursive: true});
// Freeze the executable so a concurrent Gradle rebuild cannot replace a running JVM's classpath.
const jar = path.join(output, 'qa-app.jar');
fs.copyFileSync(path.join(root, 'build', 'libs', 'bda-0.0.1-SNAPSHOT.jar'), jar);
const secret = () => `Qa!${crypto.randomBytes(20).toString('hex')}`;
const initial = secret(), changed = secret(), runtimePassword = secret();
const url = `jdbc:h2:file:${path.join(output,'synthetic').replaceAll('\\','/')};MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_ON_EXIT=FALSE`;
const env = {...process.env, BDA_MIGRATION_URL:url, BDA_MIGRATION_APPROVE_TARGET:url,
  BDA_MIGRATION_USER:'schema_owner', BDA_MIGRATION_PASSWORD:secret(),
  BDA_DB_PASSWORD:runtimePassword, BDA_BOOTSTRAP_USER:'qaadmin',
  BDA_BOOTSTRAP_EMAIL:'qa@example.test', BDA_BOOTSTRAP_PASSWORD:initial};
for (const command of ['migrate','bootstrap']) {
  const r = spawnSync('java', ['-Dloader.main=com.ibc.bda.database.DatabaseSetup','-cp',jar,'org.springframework.boot.loader.launch.PropertiesLauncher',command], {cwd:root, env, encoding:'utf8', windowsHide:true});
  fs.writeFileSync(path.join(output,`${command}.log`),((r.stdout||'')+(r.stderr||'')).replace(/PASSWORD '[^']*'/gi,'PASSWORD [REDACTED]'));
  if(r.status!==0) throw new Error(`${command} failed; inspect ${output}`);
}
const port = process.env.BDA_QA_PORT || '18085';
const base = `http://127.0.0.1:${port}`;
const server = spawn('java',['-jar',jar],{cwd:root,env:{...process.env,BDA_MAIL_ENABLED:'false',BDA_AI_MASTER_KEY:'',BDA_AI_MASTER_KEY_FILE:path.join(output,'ai-master.key'),SPRING_PROFILES_ACTIVE:'h2',BDA_DB_PASSWORD:runtimePassword,BDA_DB_URL:url+';IFEXISTS=TRUE',BDA_DB_USER:'bda',BDA_SERVER_PORT:port},windowsHide:true,stdio:['ignore','pipe','pipe']});
const log = fs.createWriteStream(path.join(output,'server.log'));
server.stdout.pipe(log); server.stderr.pipe(log);
let browser;
(async()=>{
  for(let i=0;i<160;i++) { try { if((await fetch(base+'/login')).ok) break; } catch {} if(server.exitCode!==null) throw new Error('Server exited'); await new Promise(r=>setTimeout(r,250)); }
  browser=await chromium.launch({headless:true,...(process.env.BDA_QA_BROWSER?{executablePath:process.env.BDA_QA_BROWSER}:{})});
  const page=await browser.newPage({viewport:{width:1440,height:1000}});
  const errors=[]; page.on('pageerror',e=>errors.push(e.message));
  await page.goto(base+'/login');await page.locator('.brand-art img').evaluate(img=>img.decode());if(!await page.getByText('Bioanalytical Document Automation & Intelligence',{exact:true}).count())throw new Error('Missing English brand description');await page.screenshot({animations:'disabled',path:path.join(output,'01-login.png'),fullPage:true});await page.setViewportSize({width:390,height:844});await page.screenshot({animations:'disabled',path:path.join(output,'16-login-mobile.png'),fullPage:true});if(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1))throw new Error('Login brand overflow');await page.setViewportSize({width:1440,height:1000});
  await page.locator('[name=username]').fill('qaadmin'); await page.locator('[name=password]').fill(initial);
  await page.getByRole('button',{name:'로그인',exact:true}).click(); await page.waitForURL('**/account/password?required');
  await page.locator('[name=currentPassword]').fill(initial);await page.locator('[name=newPassword]').fill(changed);await page.locator('[name=confirmation]').fill(changed);
  await page.getByRole('button',{name:'변경 후 다시 로그인'}).click();await page.waitForURL('**/login?changed');
  await page.locator('[name=username]').fill('qaadmin');await page.locator('[name=password]').fill(changed);await page.getByRole('button',{name:'로그인',exact:true}).click();await page.waitForURL(base+'/');
  await page.screenshot({animations:'disabled',path:path.join(output,'02-dashboard.png'),fullPage:true});
  if(await page.locator('.workspace-nav a[href="/notices"]').count()!==1||await page.locator('.workspace-nav a[href="/admin/notices"]').count())throw new Error('Duplicate notices navigation');if(await page.locator('.workspace-nav a[href^="/account/"]').count())throw new Error('Ungrouped account navigation');
  await page.locator('#sidebar-toggle').click();await page.locator('#workspace-sidebar').waitFor({state:'hidden'});await page.screenshot({animations:'disabled',path:path.join(output,'13-sidebar-hidden.png'),fullPage:true});await page.reload();await page.locator('#workspace-sidebar').waitFor({state:'hidden'});await page.locator('#sidebar-toggle').click();await page.locator('#workspace-sidebar').waitFor({state:'visible'});
  await page.getByRole('button',{name:'계정 설정',exact:true}).click();await page.screenshot({animations:'disabled',path:path.join(output,'14-account-menu.png'),fullPage:true});await page.locator('#account-menu').getByRole('link',{name:'내 정보',exact:true}).click();await page.waitForURL('**/account/profile');await page.locator('[name=userName]').fill('QA 수정 성명');await page.locator('[name=email]').fill('updated@example.test');await page.getByRole('button',{name:'내 정보 저장',exact:true}).click();await page.waitForURL('**/account/profile?saved');if((await page.locator('.sidebar .profile strong').innerText())!=='QA 수정 성명')throw new Error('Profile display not refreshed');await page.screenshot({animations:'disabled',path:path.join(output,'11-profile.png'),fullPage:true});await page.setViewportSize({width:390,height:844});await page.screenshot({animations:'disabled',path:path.join(output,'12-profile-mobile.png'),fullPage:true});if(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1)){console.error(await page.evaluate(()=>JSON.stringify({width:innerWidth,scroll:document.documentElement.scrollWidth,elements:[...document.querySelectorAll('.main,.topbar,.page-content,.profile-form,#workspace-sidebar')].map(e=>({class:e.className,x:e.getBoundingClientRect().x,width:e.getBoundingClientRect().width,scroll:e.scrollWidth,margin:getComputedStyle(e).marginLeft}))})));throw new Error('Profile mobile overflow');}await page.locator('#sidebar-toggle').click();await page.locator('#workspace-sidebar').waitFor({state:'visible'});await page.screenshot({animations:'disabled',path:path.join(output,'15-mobile-drawer.png'),fullPage:true});await page.keyboard.press('Escape');await page.locator('#workspace-sidebar').waitFor({state:'hidden'});await page.setViewportSize({width:1440,height:1000});
  const resetContext=await browser.newContext({viewport:{width:1440,height:1000}});const resetPage=await resetContext.newPage();
  await resetPage.goto(base+'/login');const companyLogo=resetPage.locator('.company-footer img');
  if(!await companyLogo.evaluate(img=>img.complete && img.naturalWidth>0))throw new Error('Company logo failed to load');
  await resetPage.getByRole('link',{name:'비밀번호 초기화',exact:true}).click();await resetPage.locator('[name=username]').fill('qaadmin');
  await resetPage.getByRole('button',{name:'비밀번호 변경 이메일 발송'}).click();await resetPage.waitForURL('**/password-reset?requested');
  if(!await resetPage.getByRole('status').count())throw new Error('Reset request feedback missing');
  await resetPage.screenshot({animations:'disabled',path:path.join(output,'20-password-reset-request.png'),fullPage:true});
  await resetPage.setViewportSize({width:390,height:844});await resetPage.goto(base+'/login');
  if(await resetPage.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1))throw new Error('Login logo mobile overflow');
  await resetPage.screenshot({animations:'disabled',path:path.join(output,'21-login-company-mobile.png'),fullPage:true});await resetContext.close();
  await page.goto(base+'/admin/users/new');
  const userForm=page.locator('form[action$="/users/save"]').first();
  await userForm.locator('[name=userId]').fill('qauser');await userForm.locator('[name=userName]').fill('합성 시험 사용자');await userForm.locator('[name=email]').fill('user@example.test');await userForm.locator('[name=password]').fill(secret());await userForm.locator('[name=roles][value=ADMIN]').check();await userForm.locator('[name=reason]').fill('브라우저 신규 등록 시험');
  await userForm.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/users?saved');
  if(!await page.getByText('qauser',{exact:true}).count())throw new Error('User creation failed');
  await page.screenshot({animations:'disabled',path:path.join(output,'03-users.png'),fullPage:true});
  await page.goto(base+'/admin/users/new');
  const inviteForm=page.locator('form[action$="/users/save"]').first();
  if(!await inviteForm.locator('[name=roles][value=USER]').isChecked())throw new Error('USER is not selected by default');
  for(const [name,value] of Object.entries({userId:'qainvite',userName:'합성 이메일 초대',email:'qainvite@example.test',reason:'메일 비활성 합성 초대 시험'}))await inviteForm.locator(`[name=${name}]`).fill(value);
  await page.screenshot({animations:'disabled',path:path.join(output,'17-invitation-form.png'),fullPage:true});
  await inviteForm.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/users/qainvite/edit?registered');
  if(!await page.getByText('메일 발송이 비활성화되어 있거나 설정이 누락되었습니다.',{exact:false}).count())throw new Error('Invitation status is missing');
  await page.screenshot({animations:'disabled',path:path.join(output,'18-invitation-pending.png'),fullPage:true});
  await page.goto(base+'/admin/permissions?userId=qauser');
  await page.locator('[name=grants][value="codes:VIEW"]').check();await page.locator('[name=reason]').fill('합성 계정 코드 조회 허용');await page.getByRole('button',{name:'권한 저장'}).click();await page.waitForURL('**/admin/permissions?saved');
  await page.goto(base+'/admin/codes/new');const codeForm=page.locator('form[action$="/codes/save"]').first();
  for(const [name,value] of Object.entries({groupCode:'QA_TEST',groupName:'합성 시험',codeValue:'ONE',codeName:'시험 코드',reason:'브라우저 저장 시험'}))await codeForm.locator(`[name=${name}]`).fill(value);
  await codeForm.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/codes?saved');if((await page.locator('.topbar strong').innerText())!=='공통코드 관리')throw new Error('Breadcrumb title mismatch');await page.screenshot({animations:'disabled',path:path.join(output,'04-codes.png'),fullPage:true});
  page.on('dialog', dialog => dialog.accept());
  let codeRow=page.locator('tbody tr').filter({hasText:'QA_TEST'});
  await codeRow.getByRole('link',{name:'수정',exact:true}).click();
  await page.locator('[name=codeName]').fill('시험 코드 수정');await page.locator('[name=reason]').fill('브라우저 수정 시험');await page.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/codes?saved');
  codeRow=page.locator('tbody tr').filter({hasText:'QA_TEST'});await codeRow.locator('summary').click();await codeRow.locator('[name=reason]').fill('합성 코드 삭제 시험');await codeRow.getByRole('button',{name:'삭제',exact:true}).click();await page.waitForURL('**/admin/codes?deactivated');
  await page.locator('tbody tr').filter({hasText:'QA_TEST'}).getByRole('link',{name:'수정',exact:true}).click();await page.locator('[name=active]').check();await page.locator('[name=reason]').fill('합성 코드 복원');await page.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/codes?saved');
  await page.goto(base+'/admin/notices/new');const today=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Seoul'}).format(new Date());
  await page.locator('[name=title]').fill('중요 합성 공지');await page.locator('[name=content]').fill('상단 고정·팝업·조회수 시험 자료입니다.');await page.locator('[name=startDate]').fill(today);await page.locator('[name=endDate]').fill(today);await page.locator('[name=pinned]').check();await page.locator('[name=popup]').check();await page.locator('[name=reason]').fill('브라우저 공지 등록 시험');await page.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/notices?saved');
  await page.goto(base+'/notices');await page.getByRole('link',{name:'중요 합성 공지',exact:true}).click();await page.getByText('조회 1회',{exact:false}).waitFor();
  await page.goto(base+'/');await page.locator('dialog[open]').waitFor();await page.screenshot({animations:'disabled',path:path.join(output,'07-popup.png'),fullPage:true});await page.setViewportSize({width:390,height:844});await page.screenshot({animations:'disabled',path:path.join(output,'10-popup-mobile.png'),fullPage:true});const popupLayout=await page.locator('dialog[open]').evaluate(el=>{const check=el.querySelector('.check-row').getBoundingClientRect(),actions=el.querySelector('.notice-popup-actions').getBoundingClientRect();return {overflow:el.scrollWidth>el.clientWidth+1,overlap:Math.min(check.right,actions.right)>Math.max(check.left,actions.left)&&Math.min(check.bottom,actions.bottom)>Math.max(check.top,actions.top)};});if(popupLayout.overflow||popupLayout.overlap)throw new Error('Popup footer overlap or overflow');await page.setViewportSize({width:1440,height:1000});await page.locator('.dismiss-today').check();await page.locator('dialog[open]').getByRole('button',{name:'닫기',exact:true}).click();await page.reload();if(await page.locator('dialog[open]').count())throw new Error('Today dismissal failed');
  await page.goto(base+'/admin/menus/new');await page.locator('[name=name]').fill('합성 계정 바로가기');await page.locator('[name=menuUrl]').selectOption('/#account');await page.locator('[name=reason]').fill('메뉴 등록 시험');await page.getByRole('button',{name:'저장',exact:true}).click();await page.waitForURL('**/admin/menus?saved');if(await page.locator('.sidebar nav svg.ui-icon').count()<4)throw new Error('Missing vector menu icons');const editStyle=await page.locator('tbody a.action-edit').first().evaluate(el=>({height:el.getBoundingClientRect().height,border:getComputedStyle(el).borderTopStyle}));if(editStyle.height<32||editStyle.border==='none')throw new Error('Edit action style missing');await page.screenshot({animations:'disabled',path:path.join(output,'09-menus.png'),fullPage:true});
  await page.goto(base+'/admin/access-logs');const displayedTime=await page.locator('.log-time').first().innerText();if(Math.abs(Date.now()-Date.parse(displayedTime.replace(' ','T')+'+09:00'))>120000)throw new Error('KST timestamp mismatch');await page.screenshot({animations:'disabled',path:path.join(output,'08-access.png'),fullPage:true});
  await page.goto(base+'/account/signature');const canvas=page.locator('#signature-canvas');const box=await canvas.boundingBox();
  await page.mouse.move(box.x+40,box.y+40);await page.mouse.down();await page.mouse.move(box.x+180,box.y+100,{steps:15});await page.mouse.move(box.x+260,box.y+30,{steps:10});await page.mouse.up();
  const signForm=page.locator('#signature-form');await signForm.locator('[name=currentPassword]').fill(changed);await signForm.locator('[name=reason]').fill('합성 자필 서명 등록');await signForm.getByRole('button',{name:'본인 서명 등록'}).click();await page.waitForURL('**/account/signature?saved');
  if(!await page.getByText('버전 1 · 사용 중',{exact:true}).count())throw new Error('Signature not registered');
  await page.screenshot({animations:'disabled',path:path.join(output,'05-signature.png'),fullPage:true});
  await page.goto(base+'/admin/ai-services');await page.getByText('새 AI 서비스 등록',{exact:true}).click();
  const aiCreate=page.locator('form[action$="/ai-services/save"]').first();
  for(const [name,value] of Object.entries({serviceCode:'QA_MOCK_AI',serviceName:'브라우저 검증 AI',baseUrl:'mock://local',credential:'synthetic-browser-provider-key',reason:'합성 AI 서비스 등록'}))await aiCreate.locator(`[name=${name}]`).fill(value);
  await aiCreate.locator('[name=providerType]').selectOption('MOCK');await aiCreate.locator('[name=adapterType]').selectOption('MOCK');
  await aiCreate.locator('[name=enabled]').check();await aiCreate.getByRole('button',{name:'서비스 등록',exact:true}).click();await page.waitForURL('**/admin/ai-services?serviceId=*');
  if(!await page.locator('.ai-service-card .badge').filter({hasText:/^활성$/}).count())throw new Error('CRM-style local activation failed');await page.screenshot({animations:'disabled',path:path.join(output,'25-ai-crm-local-active.png'),fullPage:true});
  const aiServiceId=new URL(page.url()).searchParams.get('serviceId');await page.getByText('mock-text-v1',{exact:true}).first().waitFor({state:'visible'});
  await page.screenshot({animations:'disabled',path:path.join(output,'22-ai-services.png'),fullPage:true});
  await page.getByText('모의 텍스트 모델 · 설정 / 생성 테스트',{exact:true}).click();const modelEdit=page.locator('.ai-model-form').first();
  await modelEdit.locator('[name=enabled]').check();await modelEdit.locator('[name=displayName]').fill('합성 분석 모델');await modelEdit.locator('[name=reason]').fill('모델 활성 및 표시명 검증');
  await modelEdit.getByRole('button',{name:'모델 설정 저장',exact:true}).click();await page.waitForURL('**/admin/ai-services?serviceId=*');
  await page.getByText('합성 분석 모델 · 설정 / 생성 테스트',{exact:true}).click();const generation=page.locator('.ai-generation-form').first();await generation.locator('[name=confirmGeneration]').check();await generation.getByRole('button',{name:'선택 모델 생성 테스트'}).click();
  await page.waitForURL('**/admin/ai-services?serviceId=*&jobId=*');await page.locator('#ai-job-status[data-state=SUCCEEDED]').waitFor({state:'visible'});
  await page.getByText('서비스 설정 수정',{exact:true}).click();const aiEdit=page.getByText('서비스 설정 수정',{exact:true}).locator('..').locator('form');await aiEdit.locator('[name=enabled]').check();await aiEdit.locator('[name=reason]').fill('검증 후 서비스 활성');await aiEdit.getByRole('button',{name:'서비스 설정 저장',exact:true}).click();await page.waitForURL('**/admin/ai-services?serviceId=*');
  if(!await page.locator('.ai-service-card .badge').filter({hasText:'활성'}).count())throw new Error('AI service activation failed');
  await page.screenshot({animations:'disabled',path:path.join(output,'23-ai-generation-verified.png'),fullPage:true});
  await page.emulateMedia({reducedMotion:'reduce'});await page.setViewportSize({width:390,height:844});await page.screenshot({animations:'disabled',path:path.join(output,'24-ai-mobile.png'),fullPage:true});if(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1)){console.error(await page.evaluate(()=>[...document.querySelectorAll('main *')].filter(e=>e.getBoundingClientRect().right>innerWidth+1).slice(0,12).map(e=>({tag:e.tagName,class:e.className,width:e.getBoundingClientRect().width,text:e.textContent.slice(0,60)}))));throw new Error('AI mobile overflow');}
  await page.setViewportSize({width:390,height:844});await page.goto(base+'/admin/codes');
  if(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1))throw new Error('Mobile horizontal overflow');
  await page.screenshot({animations:'disabled',path:path.join(output,'06-mobile.png'),fullPage:true});
  await page.setViewportSize({width:1440,height:1000});await page.goto(base+'/admin/permissions?userId=qaadmin');
  const ownPermissions=page.locator('form[action$="/permissions/save"]');
  const implicitView=ownPermissions.locator('[name=grants][value="users:VIEW"]');
  if(!await implicitView.isChecked() || !await implicitView.isDisabled())throw new Error('SYSTEM_ADMIN VIEW is not automatic in UI');
  await ownPermissions.locator('[name=reason]').fill('합성 시험 자동 조회 확인');await ownPermissions.getByRole('button',{name:'권한 저장'}).click();await page.waitForURL('**/login?expired');
  await page.locator('[name=username]').fill('qaadmin');await page.locator('[name=password]').fill(changed);await page.getByRole('button',{name:'로그인',exact:true}).click();await page.waitForURL(base+'/');
  if(!await page.locator('.workspace-nav a[href="/admin/audit-events"]').count() || !await page.locator('.workspace-nav a[href="/admin/access-logs"]').count())throw new Error('SYSTEM_ADMIN history navigation missing after explicit VIEW grants removed');
  await page.goto(base+'/admin/permissions?userId=qaadmin');await page.screenshot({animations:'disabled',path:path.join(output,'19-system-admin-automatic-view.png'),fullPage:true});
  if(errors.length)throw new Error(errors.join('\n'));
  fs.writeFileSync(path.join(output,'result.json'),JSON.stringify({status:'PASS',checks:['explicit file DB migration','bootstrap and restricted runtime','forced password change and login','password reset request and company logo desktop/mobile','user registration','blank password invitation with mail disabled and default USER','CRM-style local activation without generation prerequisites','AI service create/auto sync/model activation/generation test/service activation/mobile layout','permission save','SYSTEM_ADMIN automatic VIEW with explicit VIEW removed','code registration','canvas PNG registration','mobile overflow','code update/deactivate/restore','pinned popup and today dismissal','notice detail count','menu registration','filtered access history'],screenshots:25},null,2));
  console.log(`Browser QA PASS: ${output}`);
})().catch(e=>{console.error(e.message);process.exitCode=1;}).finally(async()=>{if(browser)await browser.close();server.kill();log.end();});



