package com.ibc.bda.document;
import java.util.*;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class ResourceDataTest {
 @Test void enteredMolecularWeightAndPercentScaleArePreserved(){var master=ResourceData.parse(Map.of("name_ko","시험 물질","name_en","QA Standard","display_name","QA","molecular_weight","449.00"),false);var lot=ResourceData.parse(Map.of("lot_label","LOT","lot_number","L001","quality_label","PURITY","quality_percent","99.90","water_percent","0.10","as_molecular_weight","412.54"),true);var output=ResourceData.project(master,lot);assertEquals("449.00",master.get("molecular_weight"));assertEquals("99.90 % (Water content: 0.10 %)",output.get("quality_display"));assertEquals("449.00 g/mol (As QA, 412.54 g/mol)",output.get("molecular_weight_display"));}
}
