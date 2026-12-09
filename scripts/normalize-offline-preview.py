"""Read only exported metadata and normalize it for the offline design prototype.

No database access, app startup, business values, alias publication or inferred bindings.
"""
from __future__ import annotations

import argparse
from collections import Counter, defaultdict
from copy import deepcopy
import hashlib
import json
from pathlib import Path
import re


ROOT = Path(__file__).resolve().parents[1]
DEFAULT = ROOT / "build/analysis/uiux-preview-20261207"
RICH = {
    "mvp.purpose.full", "mvp.purpose.partial",
    "mvp.method.description.full", "mvp.method.description.partial",
}
RESULT_COLUMNS = [
    ("batch_id", "배치 식별자"), ("sample_id", "시료 식별자"),
    ("validation_item", "검증 항목"), ("qc_level", "QC 수준"),
    ("repeat_no", "반복 차수"), ("nominal_value", "명목 농도"),
    ("measured_value", "측정 농도"), ("unit", "농도 단위"),
    ("qualifier", "결과 구분"),
]
CONTRACTS = [
    ("REAGENT", "study.reagent_usages", "과제 시약 사용 목록", [
        ("name", "시약명"), ("cas_no", "CAS 번호"),
        ("specification", "규격"), ("manufacturer", "제조사")]),
    ("EQUIPMENT", "study.equipment_usages", "과제 기기 사용 목록", [
        ("name", "기기명"), ("model", "모델"),
        ("manufacturer", "제조사"), ("country", "제조국")]),
]


def parse(value, fallback=None):
    if value is None:
        return {} if fallback is None else fallback
    if isinstance(value, (list, dict)):
        return value
    try:
        return json.loads(value)
    except (ValueError, TypeError):
        return {} if fallback is None else fallback


def example(key: str, field_type: str, label: str) -> str:
    """Clearly synthetic examples, never copied from business records."""
    exact = {
        "project.study_no": "DEMO-MV-001", "study.study_no": "DEMO-MV-001",
        "project.analyte_name": "Example analyte", "method.analyte_display_name": "Example analyte",
        "project.species": "Human (시안)", "method.species": "Human (시안)",
        "project.matrix": "Plasma (시안)", "method.matrix": "Plasma (시안)",
        "document.protocol_no": "DEMO-MV-001-P", "document.version_no": "1.0",
        "template.form_no": "BPF/ANA/D/023_05", "template.effective_date": "2026-04-30",
        "phase1.reagents": "5 (기존 선택 개수 표시 예시)",
        "phase1.equipment": "2 (기존 선택 개수 표시 예시)",
        "collection.reagent.name": "Acetic acid", "collection.reagent.cas_no": "64-19-7",
        "collection.reagent.specification": "≥99.0%", "collection.reagent.manufacturer": "Sigma-Aldrich",
        "collection.equipment.name": "LC", "collection.equipment.model": "LC-40 (시안)",
        "collection.equipment.manufacturer": "제조사 예시", "collection.equipment.country": "Japan",
        "batch_id": "DEMO-BATCH-01", "sample_id": "DEMO-SAMPLE-01",
        "validation_item": "Accuracy (시안)", "qc_level": "LQC (시안)",
        "repeat_no": "1", "nominal_value": "1.00", "measured_value": "1.02",
        "unit": "ng/mL (시안)", "qualifier": "VALUE",
    }
    if key in exact:
        return exact[key]
    if key in RICH:
        return "본 시험은 $$project.analyte_name$$의 분석방법을 검증하기 위한 시험입니다. (시안 문구)"
    if field_type == "DATE":
        return "2027-01-15 (시안)"
    if field_type == "DECIMAL":
        return "1.00 (시안)"
    if field_type == "COLLECTION":
        return "검증 결과 행 목록 예시"
    if key.endswith(".label"):
        return label.replace(" 역할명", "").replace(" 일정명", "")
    if key.startswith("person."):
        return "홍길동 (시안 인물)"
    if key.endswith(".email"):
        return "demo@example.org"
    if key.endswith(".phone"):
        return "02-0000-0000 (시안)"
    if key.endswith(".website"):
        return "https://example.org"
    if "address" in key:
        return "시안용 기관 주소"
    if "facility" in key or key.startswith("organization.") or key.startswith("sponsor."):
        return "예시 분석기관" if "name_en" not in key else "Example Analysis Laboratory"
    if key.endswith(".cas_no"):
        return "CAS 번호 예시"
    if key.endswith((".rows", "_rows")):
        return "행별 입력 예시 (반복 출력은 별도 검토)"
    return f"{label} 예시"


def normalize(inv: dict) -> dict:
    definitions = inv["definitions"]
    by_key = {f["field_key"]: f for f in definitions}
    assert len(by_key) == len(definitions), "Duplicate semantic field definition"
    catalog = inv["catalog"][0] if inv.get("catalog") else {}
    catalog_id = catalog.get("catalog_revision_id", "")
    grouped = {f["field_key"]: (g, f) for g in inv.get("groups", []) for f in g["fields"]}
    existing = inv.get("existingMaps", [])
    usage = Counter(m.get("field_key") for m in existing if m.get("field_key"))
    for mapping in existing:
        for column in parse(mapping.get("collection_json")).get("columns", []):
            if column.get("field_key"):
                usage[column["field_key"]] += 1

    fields = []
    for row in definitions:
        key = row["field_key"]
        original_group, enriched = grouped.get(key, ({"key": "other", "label": "기타 항목"}, row))
        group, group_label = original_group["key"], original_group["label"]
        mode = "derived" if row.get("authority_type") == "DERIVED" else "repeat-column" if row.get("read_adapter_id") == "COLLECTION_ITEM" else "rich" if key in RICH else "scalar"
        status = "pending" if mode == "derived" else "limited" if mode == "repeat-column" else "current"
        help_text = enriched.get("picker_help") or "현재 시스템에 정의된 입력 항목입니다. 출력 위치와 입력 원천을 검토하여 연결합니다."
        if mode == "derived":
            help_text = "파생 항목 정의입니다. 자동 계산·표시 규칙은 검증 예정이며 일반 값의 자동 연결 대상으로 확정하지 않습니다."
        elif mode == "repeat-column":
            group, group_label = "repeat-columns", "반복 표의 출력 열"
            help_text = "현재 시약·기기 4열 반복 표의 행별 출력 항목입니다. 일반 값과 분리하여 부모 사용 목록 아래에 연결합니다."
        elif mode == "rich":
            group, group_label = "rich-text", "밸리데이션 목적·분석방법 문안"
            help_text = "전체·부분 문안 구분과 원본 Word 위치를 확인하여 연결합니다. 문안 내부의 변수도 별도 확인합니다."
        if key.startswith("schedule."):
            group, group_label = "schedule", "과제·계획서 · 분석 일정"
        elif key.startswith(("role.", "person.")):
            group, group_label = "people", "과제·계획서 · 기관·과제 담당자"
        if key in {"phase1.reagents", "phase1.equipment"}:
            help_text += " 이 기존 항목은 선택 개수 표시용 정의입니다. 실제 행 반복 부모 study.reagent_usages / study.equipment_usages와 구분합니다."
        label = enriched.get("picker_name") or row["label"]
        field = {
            "id": "FIELD:" + key, "key": key, "label": label,
            "physical": row.get("physical_source_path") or "",
            "fieldId": row.get("field_definition_id") or "", "catalogId": catalog_id,
            "group": group, "groupLabel": group_label,
            "path": enriched.get("path") or group_label + " > " + label,
            "help": help_text, "type": row.get("value_type", "TEXT"),
            "unit": "μL" if "μL" in label else "", "dimension": row.get("dimension_code") or "",
            "mode": mode, "status": status, "usage": usage[key],
            "currentMapCount": usage[key], "example": example(key, row.get("value_type", "TEXT"), label),
            "eligible": mode != "derived", "namespace": "FIELD",
            "pickerStage": original_group["key"], "businessEditable": bool(row.get("editable")),
            "raw": deepcopy(row),
        }
        fields.append(field)

    report_modes = {
        "IMPORT_PLAN": ("mvr-plan", "보고서 매핑 · 계획서 가져오기"),
        "REPORT_INPUT": ("mvr-input", "보고서 매핑 · 실제일·보고서 입력"),
        "RESULT_FILE": ("mvr-results", "보고서 매핑 · 결과자료 연결"),
    }
    for row in inv.get("reportFields", []):
        key, label = row["field_key"], row["label"]
        group, group_label = report_modes.get(row["source_mode"], ("mvr", "보고서 매핑 항목"))
        fields.append({
            "id": "MVR:" + key, "key": key, "label": label,
            "physical": "bda_report_field (별도 보고서 항목 사전)", "fieldId": "", "catalogId": "",
            "group": group, "groupLabel": group_label, "path": group_label + " > " + label,
            "help": "MVR 별도 매핑 사전입니다. 계획서 → 보고서, 결과자료 → 보고서, 보고서 → Word의 각 원천 모드를 구분합니다. MVP 일반 값 목록과 혼합하지 않습니다.",
            "type": row["value_type"], "unit": "", "mode": "report", "status": "limited",
            "usage": 0, "currentMapCount": 0, "example": example(key, row["value_type"], label),
            "eligible": True, "namespace": "MVR", "sourceMode": row["source_mode"],
            "raw": deepcopy(row),
        })
    for key, label in RESULT_COLUMNS:
        fields.append({
            "id": "RESULT:" + key, "key": key, "label": label,
            "physical": "result.observations[]." + key, "fieldId": "", "catalogId": "",
            "group": "mvr-result-columns", "groupLabel": "보고서 검증 결과 목록의 출력 열",
            "path": "보고서 매핑 > 검증 결과 행 목록 > " + label,
            "help": "현재 결과자료 프로필의 자식 열 정의입니다. Field ID를 새로 만든 항목이 아닙니다. 입력 unit은 Word에서 unit_symbol로 표시됩니다." if key == "unit" else "현재 결과자료 프로필의 자식 열 정의입니다. 일반 값과 분리하여 검증 결과 행 목록 안에서 연결합니다.",
            "type": "DECIMAL" if key in {"nominal_value", "measured_value"} else "INTEGER" if key == "repeat_no" else "TEXT",
            "unit": "", "mode": "result-column", "status": "limited", "usage": 0,
            "currentMapCount": 0, "example": example(key, "TEXT", label), "eligible": True,
            "namespace": "RESULT", "parentKey": "result.observations", "raw": {"sourceClass": "ReportDatasetValidator.COLUMNS", "outputKey": "unit_symbol" if key == "unit" else key},
        })

    collections = []
    for role, parent, label, columns in CONTRACTS:
        keys = ["collection." + role.lower() + "." + key for key, _ in columns]
        collections.append({
            "id": "LIST:" + parent, "parentKey": parent, "key": parent, "label": label,
            "fieldId": "", "catalogId": "", "mode": "repeat-list", "status": "limited",
            "group": "repeat-lists", "role": role, "eligible": True,
            "physical": "bda_study_resource_use.content_json", "currentMapCount": sum(m.get("repeat_source") == role for m in existing),
            "sourceClass": "CollectionTableSpec", "policy": "MVP_COLLECTION_032",
            "help": "과제에 포함한 사용 행만 반복합니다. 마스터 전체가 자동 출력되지는 않습니다. 부모 목록은 필드 정의 행이 아니며 임의 Field ID를 만들지 않습니다.",
            "columns": [{"key": key, "label": label, "fieldKey": fk, "fieldId": by_key[fk]["field_definition_id"], "catalogId": catalog_id, "fieldRowId": "FIELD:" + fk} for (key, label), fk in zip(columns, keys)],
        })

    aliases = defaultdict(set)
    for a in inv.get("aliases", []):
        if a.get("state") == "ACTIVE":
            aliases[a["alias_path"]].add(a["field_definition_id"])
    by_id = {f["field_definition_id"]: f["field_key"] for f in definitions}
    physical = defaultdict(set)
    for row in definitions:
        if row.get("physical_source_path"):
            physical[row["physical_source_path"]].add(row["field_key"])
    old_by_key = defaultdict(list)
    for mapping in existing:
        old_by_key[mapping["target_key"]].append(mapping)

    occurrences = []
    for target in inv["wordInventory"]["targets"]:
        if target["kind"] == "TABLE_CELL":
            continue
        candidates, references, match_messages = set(), set(), []
        for old in old_by_key.get(target["targetKey"], []):
            locator = parse(old.get("locator_json"))
            compare = ["targetKey", "raw", "kind", "part", "startPath", "endPath", "start", "end"]
            if not all(locator.get(k) == target.get(k) for k in compare):
                continue
            if old.get("field_key") in by_key:
                references.add(old["field_key"])
            if old.get("repeat_source") in {"REAGENT", "EQUIPMENT"}:
                references.add("study." + old["repeat_source"].lower() + "_usages")
        raw = target.get("raw", "")
        if target["kind"] == "RICH_TEXT_BLOCK" and target.get("suggestedFieldKey") in RICH:
            candidates.add(target["suggestedFieldKey"])
            match_messages.append("Word 문안 구분과 일치하는 항목 제안")
        elif target["kind"] == "TABLE_REPEAT":
            header = [re.sub(r"\s+", "", h).lower() for h in target.get("headers", [])]
            for role, parent, _, columns in CONTRACTS:
                expected = ["name", "casno.", "specification", "manufacturer"] if role == "REAGENT" else ["name", "model", "manufacturer", "country"]
                if header == expected:
                    candidates.add(parent)
                    match_messages.append("4열 표 제목에 따른 현재 제한형 사용 목록 제안")
        else:
            for token in re.findall(r"\$\$(.*?)\$\$|\{\{(.*?)\}\}|##(.*?)##", raw):
                alias = next((s.strip() for s in token if s), "")
                if alias in by_key:
                    candidates.add(alias)
                    match_messages.append("등록된 의미 키 직접 일치")
                elif alias in physical:
                    candidates.update(physical[alias])
                    match_messages.append("물리 경로 일치 후보 · 역할·선택자 확인 필요")
                else:
                    found = {by_id[i] for i in aliases.get(alias, set()) if i in by_id}
                    candidates.update(found)
                    if found:
                        match_messages.append("등록된 활성 별칭 일치 제안")
        candidates.update(references)
        deferred = target["kind"] == "CONDITION" or not target.get("inPhase") or bool(target.get("unbalanced"))
        if references:
            match_messages.insert(0, "기존 양식의 위치 키·원문·경계가 같은 참조 연결 · 새 양식에서 재확인")
        if not candidates:
            match_messages.append("자동 확정할 수 없음 · 연결할 입력 항목을 검토하여 지정")
        occurrences.append({
            "key": target["targetKey"], "targetKey": target["targetKey"], "raw": raw,
            "kind": target["kind"], "scope": target.get("scope", "BODY"),
            "sectionKey": target.get("sectionKey", ""), "sectionTitle": target.get("sectionTitle", ""),
            "context": target.get("context", ""), "inPhase": bool(target.get("inPhase")),
            "candidateKeys": sorted(candidates), "existingReferenceKeys": sorted(references),
            "candidateIds": ["FIELD:" + k if k in by_key else "LIST:" + k for k in sorted(candidates)],
            "matchReason": " / ".join(dict.fromkeys(match_messages)),
            "status": "deferred" if deferred else "pending", "confirmed": False,
            "locator": {k: target.get(k) for k in ["part", "source", "startPath", "endPath", "start", "end", "order", "tablePath"] if k in target},
            "rawMetadata": deepcopy(target),
        })

    outline = []
    for section in inv["wordOutline"]:
        copy = deepcopy(section)
        copy["id"] = section["key"]
        copy["label"] = (section.get("number", "") + " " + section["title"]).strip()
        copy["occurrenceKeys"] = [o["key"] for o in occurrences if o["sectionKey"] == section["key"]]
        copy["count"] = len(copy["occurrenceKeys"])
        outline.append(copy)

    group_order = [g["key"] for g in inv.get("groups", [])] + ["rich-text", "repeat-columns", "mvr-plan", "mvr-input", "mvr-results", "mvr-result-columns"]
    grouped_rows = defaultdict(list)
    for f in fields:
        grouped_rows[f["group"]].append(f)
    groups = [{"key": key, "label": grouped_rows[key][0]["groupLabel"], "count": len(grouped_rows[key]), "fieldIds": [f["id"] for f in grouped_rows[key]]} for key in dict.fromkeys(group_order + list(grouped_rows)) if grouped_rows[key]]
    stats = {
        "definitionCount": len(definitions), "reportFieldCount": len(inv.get("reportFields", [])),
        "resultColumnCount": len(RESULT_COLUMNS), "fieldCount": len(fields), "collectionCount": len(collections),
        "currentMappingCount": len(existing), "wordTargetCount": len(inv["wordInventory"]["targets"]),
        "occurrenceCount": len(occurrences), "outlineCount": len(outline),
        "modes": dict(Counter(f["mode"] for f in fields)), "statuses": dict(Counter(f["status"] for f in fields)),
        "wordKinds": dict(Counter(o["kind"] for o in occurrences)),
        "exactReferenceOccurrenceCount": sum(bool(o["existingReferenceKeys"]) for o in occurrences),
        "proposedOccurrenceCount": sum(bool(o["candidateKeys"]) for o in occurrences),
        "confirmedOccurrenceCount": 0,
    }
    source = {
        "capturedDateKst": inv.get("capturedDateKst"), "schemaVersion": inv.get("schemaVersion", [{}])[0].get("version", ""),
        "wordFile": inv.get("wordFile"), "wordSha256": inv.get("wordSha256"),
        "catalog": deepcopy(catalog), "registeredTemplates": deepcopy(inv.get("registeredTemplates", [])),
        "definitionTable": "bda_field_definition", "reportTable": "bda_report_field",
        "readOnly": bool(inv.get("readOnly")), "containsBusinessValues": bool(inv.get("containsBusinessValues")),
        "examplesAreSynthetic": True, "newTemplateMappingsConfirmed": False,
        "note": "현재 DB 정의 전체를 표시한 개발 전 시안 자료입니다. 새 양식의 위치 연결을 확정하거나 DB에 등록하지 않습니다.",
    }
    assert len({f["id"] for f in fields}) == len(fields)
    assert {f["key"] for f in fields if f["namespace"] == "FIELD"} == set(by_key)
    assert all(not o["confirmed"] for o in occurrences)
    return {"fields": fields, "groups": groups, "collections": collections, "occurrences": occurrences, "outline": outline, "stats": stats, "source": source}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", type=Path, default=DEFAULT / "inventory.json")
    parser.add_argument("--output", type=Path, default=DEFAULT / "prototype-data.json")
    args = parser.parse_args()
    raw = args.input.read_bytes()
    result = normalize(json.loads(raw.decode("utf-8")))
    result["source"]["inventorySha256"] = hashlib.sha256(raw).hexdigest()
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(result["stats"], ensure_ascii=False))


if __name__ == "__main__":
    main()
