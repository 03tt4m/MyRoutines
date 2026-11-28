package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomFieldsTest {
    private fun field(
        kind: FieldKind,
        name: String = kind.name,
        id: String = name,
        options: List<String> = emptyList(),
    ) =
        CustomField(id = id, scope = FieldScope.TASK, name = name, kind = kind, options = options)

    @Test
    fun valuesAreStoredInOneFormatWhateverIsTyped() {
        assertEquals("2.5", FieldValues.normalize(field(FieldKind.NUMBER), "2,5"))
        assertEquals("3", FieldValues.normalize(field(FieldKind.NUMBER), " 3.0 "))
        assertNull(FieldValues.normalize(field(FieldKind.NUMBER), "tre"))
        assertEquals("", FieldValues.normalize(field(FieldKind.NUMBER), "  "))
        assertEquals("true", FieldValues.normalize(field(FieldKind.BOOLEAN), "TRUE"))
        assertEquals("2026-11-28", FieldValues.normalize(field(FieldKind.DATE), "2026-11-28"))
        assertNull(FieldValues.normalize(field(FieldKind.DATE), "28/11/2026"))
        assertEquals("2026-11-28T09:30", FieldValues.normalize(field(FieldKind.DATETIME), "2026-11-28T09:30"))
        assertEquals("4", FieldValues.normalize(field(FieldKind.RATING), "4"))
        assertNull(FieldValues.normalize(field(FieldKind.RATING), "6"))
        assertEquals("90", FieldValues.normalize(field(FieldKind.DURATION), "90"))
        assertNull(FieldValues.normalize(field(FieldKind.DURATION), "-5"))
        assertEquals("12.5", FieldValues.normalize(field(FieldKind.PERCENTAGE), "12,5"))
        assertNull(FieldValues.normalize(field(FieldKind.PERCENTAGE), "120"))
        assertEquals("Alta", FieldValues.normalize(field(FieldKind.SELECT, options = listOf("Bassa", "Alta")), "Alta"))
        assertNull(FieldValues.normalize(field(FieldKind.SELECT, options = listOf("Bassa")), "Media"))
        assertNull(FieldValues.normalize(field(FieldKind.CALCULATED), "3"))
        assertEquals("riga uno\nriga due", FieldValues.normalize(field(FieldKind.TEXT), "riga uno\nriga due  "))
    }

    @Test
    fun formulasReadNumericFieldsByName() {
        val hours = field(FieldKind.NUMBER, "Ore", id = "h")
        val rate = field(FieldKind.NUMBER, "Costo orario", id = "r")
        val total =
            CustomField("t", FieldScope.TASK, "Totale", FieldKind.CALCULATED, formula = "{ore} * {Costo orario} + 10")
        val half = CustomField("m", FieldScope.TASK, "Metà", FieldKind.CALCULATED, formula = "({Ore} - 1) / 2")
        val fields = listOf(hours, rate, total, half)

        val values = FieldValues.calculated(fields, mapOf("h" to "3", "r" to "20"))

        assertEquals(70.0, values["t"])
        assertEquals(1.0, values["m"])
        assertNull(FieldValues.calculated(fields, mapOf("h" to "3"))["t"], "an empty field leaves the result empty")
        assertNull(Formula.evaluate("{Ore} / 0") { 1.0 }, "dividing by zero gives nothing")
        assertEquals(-4.0, Formula.evaluate("-(2 * 2)") { null })
    }

    @Test
    fun aFormulaMustParseAndNameOnlyNumericFields() {
        val numbers = listOf(field(FieldKind.NUMBER, "Ore"), field(FieldKind.TEXT, "Note"))
        assertTrue(Formula.isValid("{Ore} * 2", numbers))
        assertFalse(Formula.isValid("{Note} * 2", numbers), "text cannot be multiplied")
        assertFalse(Formula.isValid("{Minuti} + 1", numbers), "unknown field")
        assertFalse(Formula.isValid("2 +", numbers))
        assertFalse(Formula.isValid("(2 + 3", numbers))
        assertFalse(Formula.isValid("2 ^ 3", numbers))
        assertFalse(Formula.isValid("", numbers))
    }

    @Test
    fun fieldsNeedADistinctNameAndTheSettingsOfTheirKind() {
        val existing = listOf(field(FieldKind.NUMBER, "Ore", id = "a"))
        val project = CustomField("p", FieldScope.PROJECT, "Ore", FieldKind.NUMBER)

        assertEquals(CustomField.FIELD_NAME, field(FieldKind.TEXT, " ", id = "b").validate(existing)?.field)
        assertEquals(CustomField.FIELD_NAME, field(FieldKind.TEXT, "{x}", id = "b").validate(existing)?.field)
        assertEquals(CustomField.FIELD_DUPLICATE, field(FieldKind.TEXT, "ore", id = "b").validate(existing)?.field)
        assertNull(project.validate(existing), "the same name is fine on projects")
        assertNull(existing.first().validate(existing), "a field does not clash with itself")
        assertEquals(CustomField.FIELD_OPTIONS, field(FieldKind.SELECT, "Fase", id = "b").validate(existing)?.field)
        val badFormula = CustomField("c", FieldScope.TASK, "Doppio", FieldKind.CALCULATED, formula = "{Ore} *")
        assertEquals(CustomField.FIELD_FORMULA, badFormula.validate(existing)?.field)
        assertNull(badFormula.copy(formula = "{Ore} * 2").validate(existing))
    }
}
