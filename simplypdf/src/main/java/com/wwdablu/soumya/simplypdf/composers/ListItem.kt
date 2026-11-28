package com.wwdablu.soumya.simplypdf.composers

import com.wwdablu.soumya.simplypdf.composers.properties.ListType
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties

/**
 * An item of a list.
 *
 * @param text Text of the item, which can be styled text such as HtmlCompat.fromHtml(...)
 * @param children Items nested under this one
 * @param childType How the nested items are marked; the type of this item's list when null
 * @param textProperties Text properties of this item; the list's when null
 */
class ListItem @JvmOverloads constructor(
    val text: CharSequence,
    val children: List<ListItem> = emptyList(),
    val childType: ListType? = null,
    val textProperties: TextProperties? = null
)
