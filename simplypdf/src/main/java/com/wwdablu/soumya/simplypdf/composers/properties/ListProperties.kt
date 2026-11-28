package com.wwdablu.soumya.simplypdf.composers.properties

import com.wwdablu.soumya.simplypdf.composers.ListComposer
import com.wwdablu.soumya.simplypdf.composers.UnitComposer

/** How the items of a list are marked. */
enum class ListType {
    /** •, then ◦ and ▪ for nested levels, or the [ListProperties.bulletSymbols] */
    BULLET,
    /** 1. 2. 3. */
    NUMBER,
    /** a. b. c. … z. aa. */
    LOWER_LETTER,
    /** A. B. C. */
    UPPER_LETTER,
    /** i. ii. iii. */
    LOWER_ROMAN,
    /** I. II. III. */
    UPPER_ROMAN
}

class ListProperties : UnitComposer.Properties() {

    /** How the items are marked. Nested items use the same type unless their parent sets another. */
    @kotlin.jvm.JvmField
    var type: ListType = ListType.BULLET

    /** Text properties of the items and their markers, unless an item has its own. */
    @kotlin.jvm.JvmField
    var textProperties: TextProperties = TextProperties()

    /** Number of the first item of a numbered, lettered or roman list. Nested lists start at 1. */
    @kotlin.jvm.JvmField
    var start: Int = 1

    /** Space before the markers of the top level of the list. */
    @kotlin.jvm.JvmField
    var indent: Int = 0

    /** Space between items. */
    @kotlin.jvm.JvmField
    var itemSpacing: Int = 4

    /** Bullets of each nesting level, repeating when there are more levels. */
    @kotlin.jvm.JvmField
    var bulletSymbols: List<String> = listOf("•", "◦", "▪")

    /** Format of numbered, lettered and roman markers, where {n} is the number, such as "{n})" or "({n})". */
    @kotlin.jvm.JvmField
    var numberFormat: String = "{n}."

    override val propId = ListComposer::class.java.name + "Properties"
}
