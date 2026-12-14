package com.ibc.bda.document;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class StrictApprovalReadiness implements ApprovalReadiness {
    @Override public List<String> unresolved(TemplateV071WordRenderer.Rendered rendered) { return ApprovalReadiness.strict(rendered); }
}
