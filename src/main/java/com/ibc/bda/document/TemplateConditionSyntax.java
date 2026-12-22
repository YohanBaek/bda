package com.ibc.bda.document;

import java.util.*;
import java.util.regex.*;

/** Bounded analysis-division comparisons. No expressions, SQL or scripting are evaluated. */
public final class TemplateConditionSyntax {
    public static final String VERSION="BDA_ANALYSIS_CONDITIONS_1";
    public static final String ADAPTER="PROJECT_CODE_REVISION_OUTPUT";
    private static final Pattern BRANCH=Pattern.compile("^\\{%\\s*(if|elseif)\\s+\\$\\$분석구분\\$\\$\\s*==\\s*(?:\"([^\"]+)\"|'([^']+)'|“([^”]+)”|‘([^’]+)’)\\s*%}$");
    private static final Pattern END=Pattern.compile("^\\{%\\s*endif\\s*%}$");
    private TemplateConditionSyntax(){}
    public record Directive(String kind,String expected){}
    public static Optional<Directive> parse(String raw){
        if(raw==null||raw.length()>512)return Optional.empty();
        if(END.matcher(raw).matches())return Optional.of(new Directive("CONDITION_END",""));
        var m=BRANCH.matcher(raw);if(!m.matches())return Optional.empty();
        String value="";for(int n=2;n<=5;n++)if(m.group(n)!=null)value=m.group(n).trim().toUpperCase(Locale.ROOT);
        if(!Set.of("FULL","PARTIAL").contains(value))return Optional.empty();
        return Optional.of(new Directive(m.group(1).equals("if")?"CONDITION_IF":"CONDITION_ELSEIF",value));
    }
    public static boolean kind(String kind){return Set.of("CONDITION_IF","CONDITION_ELSEIF","CONDITION_END").contains(kind);}
}
