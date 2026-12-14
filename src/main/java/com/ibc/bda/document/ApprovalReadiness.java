package com.ibc.bda.document;

import java.util.List;

/** Decides whether a filled document may be sent for review or approved: every rendered value must be resolved. */
@FunctionalInterface
public interface ApprovalReadiness {
    /** Unresolved positions as "fieldKey (state)"; empty when the document is complete. */
    List<String> unresolved(TemplateV071WordRenderer.Rendered rendered);

    /** Production rule: no BLOCKED and no UNSET cell (NOT_APPLICABLE with a reason is resolved). */
    static List<String> strict(TemplateV071WordRenderer.Rendered rendered) {
        return rendered.cells().stream().filter(c -> c.state().equals("BLOCKED") || c.state().equals("UNSET"))
                .map(c -> c.fieldKey() + " (" + c.state() + ")").distinct().toList();
    }
}
