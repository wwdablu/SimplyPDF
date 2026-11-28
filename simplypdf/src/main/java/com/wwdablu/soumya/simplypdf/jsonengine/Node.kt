package com.wwdablu.soumya.simplypdf.jsonengine

internal interface Node {
    companion object {
        const val CONTENTS = "contents"
        const val PAGE = "page"

        const val TYPE = "type"
        const val TYPE_PROPERTIES = "properties"

        const val TYPE_PAGE_SETUP = "setup"
        const val PAGE_SETUP_METADATA = "metadata"
        const val PAGE_SETUP_PAGE_BACKGROUND_COLOR = "pagebackgroundcolor"
        const val PAGE_SETUP_FONTS = "fonts"
        const val NEW_PAGE_BACKGROUND_COLOR = "backgroundcolor"

        const val TYPE_TEXT = "text"
        const val TYPE_IMAGE = "image"
        const val TYPE_LIST = "list"

        const val LIST_TYPE = "listtype"
        const val LIST_ITEMS = "items"
        const val LIST_START = "start"
        const val LIST_INDENT = "indent"
        const val LIST_ITEM_SPACING = "itemspacing"
        const val LIST_NUMBER_FORMAT = "numberformat"
        const val LIST_BULLETS = "bullets"

        const val COMPOSER_TEXT_CONTENT = "content"
        const val COMPOSER_TEXT_HTML = "html"

        const val COMPOSER_IMAGE_SOURCE = "source"

        const val COMPOSER_TABLE_CONTENTS = "contents"
        const val COMPOSER_TABLE_ROW = "row"
        const val COMPOSER_TABLE_WIDTH = "width"
        const val COMPOSER_TABLE_ROW_SPAN = "rowspan"

        const val SPACE_HEIGHT = "height"
    }
}