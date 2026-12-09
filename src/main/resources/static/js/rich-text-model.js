(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;if(root)root.BdaRichTextModel=api;})(typeof globalThis!=='undefined'?globalThis:this,function(){
  'use strict';
  function refreshReferences(ast,sources){const byId=new Map(sources.map(source=>[source.fieldDefinitionId,source]));return {...ast,nodes:ast.nodes.map(node=>{if(node.type!=='FIELD_REF')return {...node};const source=byId.get(node.field_definition_id);if(!source)throw new Error('더 이상 사용할 수 없는 참조 항목이 있습니다. 해당 변수를 지우고 다시 선택하세요.');return {...node,field_key:source.fieldKey,display_alias:source.displayAlias,catalog_revision_id:source.catalogRevisionId};})};}
  function clearMarks(ast){return {...ast,nodes:ast.nodes.map(node=>{const result={...node};delete result.marks;return result;})};}
  function normalize(value){return String(value||'').normalize('NFKC').toLocaleLowerCase('ko').replace(/\s+/g,'');}
  function filterSources(sources,query){const terms=String(query||'').trim().split(/\s+/).filter(Boolean).map(normalize);return sources.filter(source=>terms.every(term=>normalize(`${source.displayPath} ${source.displayAlias}`).includes(term)));}
  function insertAtRange(range,node){const last=node.nodeType===11?node.lastChild:node;range.deleteContents();range.insertNode(node);if(last)range.setStartAfter(last);range.collapse(true);}
  return {refreshReferences,clearMarks,filterSources,insertAtRange};
});
