[![](https://jitpack.io/v/wwdablu/Simplypdf.svg)](https://jitpack.io/#wwdablu/Simplypdf)

# SimplyPDF  
SimplyPDF is an android library that allows developers to generate PDF documents from within their application. It provides various composers which are used to draw various elements. It also provides a JSON template which can be used to create PDF documents. This will be useful to control the template from remote server and replace content provided by user, like forms.  

## Using it  
You can use it in gradle as following:  
~~~

maven { url 'https://jitpack.io' }

dependencies {
    implementation 'com.github.wwdablu:SimplyPDF:2.2.0'
}
~~~  
  
## PDF Document  
To obtain the PDF document, the developer needs to use the SimplyPdf class to obtain the SimplyPdfDocument. This contains the methods to access the various properties and methods for the PDF document. This is also used by the Composers to perform the required operation to write the data on it.  
  
~~~
simplyPdfDocument = SimplyPdf.with(this, new File(Environment.getExternalStorageDirectory().getAbsolutePath() + "/test.pdf"))
    .colorMode(DocumentInfo.ColorMode.COLOR)
    .paperSize(PrintAttributes.MediaSize.ISO_A4)
    .margin(Margin(startMargin, topMargin, endMargin, bottomMargin)
    .pageModifier(PageHeader())
    .firstPageBackgroundColor(Color.WHITE)
    .paperOrientation(DocumentInfo.Orientation.PORTRAIT)
    .build();
~~~  

Instead of a File, the PDF can be written to an OutputStream or a Uri, such as one from MediaStore
or the Storage Access Framework, which works with Android's scoped storage:
~~~
SimplyPdf.with(context, outputStream)   // flushed, but closing it is up to you
SimplyPdf.with(context, uri)            // opened, replaced and closed by SimplyPDF
~~~
usingJson() accepts a File, an OutputStream or a Uri in the same way.

The above setup means that a PDF document named test will be created in the external directory. The PDF document will be in color mode with the paper size as A4. The specified margins will be used and the print orientation will be portrait.
Also the background color of the first page will be white in color. Along with it page modifiers are also supported.
They are applied to each of the pages when created. One example (provided support by the library) is a page header. This
will get added everytime a new page is added to the document.

Following are the methods provided by the SimplyPdfDocument for use.
| Method/Properties                                       | Usage         |
| ------------------------------------------------------- |-------------|
| insertEmptyLines(LineCount)                             | Inserts number of empty lines in the document |
| insertEmptySpace(Height)                                | Inserts an empty content of the specified height |
| newPage(Color)                                          | Inserts a new page with the specific background color. Default: White |
| addContentHeight(Height)                                | Used by composers. Used to specify how much content drawn in the page |
| finish()                                                | Completes all the rendering and saves the PDF file. |
| text                                                    | Access the default text composer |
| image                                                   | Access the default image composer |
| table                                                   | Access the default table composer |
| usablePageWidth                                         | Usable width of the page considering margins |
| usablePageHeight                                        | Usable height of the page considering margins |
| currentPage                                             | Page object of the PDF Document. Can be used to access the page canvas |
| currentPageNumber                                       | Page number being currently worked on |
| pageContentHeight                                       | Height of the contents rendered in the current page |
| documentInfo                                            | DocumentInfo for the current PDF Document |
| lineHeight                                              | Height of a line considered by insertEmptyLines() |

*Note:* The document will be created once finish() method is called. Till then everything is occurring in-memory.

## Page background color
The background color of the pages can be set in the builder.
~~~
simplyPdfDocument = SimplyPdf.with(context, file)
    .pageBackgroundColor(Color.parseColor("#C8E6C9"))   // every page
    .firstPageBackgroundColor(Color.WHITE)             // optional: the first page only
    .build()
~~~

* pageBackgroundColor is used for the first page, unless firstPageBackgroundColor is set, and for
  pages created with newPage() without a color. Defaults to white.
* newPage(color) gives a single page its own color.
* When content does not fit and SimplyPDF starts a new page by itself, the new page keeps the color
  of the page the content continues from. Content that spills over from a green page continues on
  a green page.
* The color can be changed part way through with documentInfo.pageBackgroundColor; it applies to
  the pages created after that.

## Page footer and page numbers
A footer is drawn at the bottom of every page, on the bottom margin, and content stops above it. It is
one row of cells, side by side, and is asked for page by page so it can show the page number.
~~~
SimplyPdf.with(context, file)
    .pageFooter(PageFooter { page ->
        listOf(TextCell("Page $page", textProperties, Cell.MATCH_PARENT))
    })
    .build()
~~~
A footer that is the same on every page can be given as a list of cells: PageFooter(cells). It can also
be set or removed part way through with simplyPdfDocument.pageFooter. The total number of pages is not
known while pages are drawn, so "page X of Y" is not possible.

## Document metadata
Document properties such as the title and author can be written into the PDF. PDF viewers show them
in their document properties or info panel.
~~~
simplyPdfDocument = SimplyPdf.with(context, file)
    .metadata(DocumentMetadata(
        title = "Annual Report",
        author = "Soumya Kanti Kar",
        subject = "Results for the year",
        keywords = listOf("report", "annual"),
        creator = "My App"))
    .build()
~~~

| Property                       | Usage         |
| ------------------------------ |-------------|
| title                          | Title of the document |
| author                         | Name of the person or organisation that wrote the content |
| subject                        | What the document is about |
| keywords                       | Keywords describing the document |
| creator                        | Name of the app that created the document |
| producer                       | Software that produced the PDF. Defaults to SimplyPDF and its version |

Every property is optional, and any text, including non-Latin scripts, is supported. The creation and
modified dates are filled in automatically. The metadata is written when finish() is called, and
nothing is added to the PDF when no metadata is set.

## Composers
The classes which are responsible for drawing content onto the PDF are called Composers in this library. Currently these are the supported composers:
* TextComposer
* ImageComposer
* TableComposer
These composers allow the developer to write text and draw bitmaps on the PDF document.
TableComposer supports displaying of texts and images.
To create a custom composer, one needs to extend the UnitComposer class.

## TextComposer
TextComposer is used to perform Text operations on the document.
| Method/Properties                                               | Usage         |
| --------------------------------------------------------------- |-------------|
| write(String, TextProperties, PageWidth, xMargin, yMargin)      | Writes the text with the specified width by applying the margins. |

PageWidth has a default value set to usablePageWidth.
xMargin by default is set to 0.
yMargin by default is set to 0.

Text that does not fit in the space left on the page moves to the next page. Text taller than a page
is split between lines across as many pages as needed, starting in the space left on the current page.


## TextProperties
TextProperties are used to assign various properties that are associated with the TextComposer.
| Method/Properties              | Usage         |
| ------------------------------ |-------------|
| textSize                       | Set the size of the text to be displayed |
| textColor                      | Set the color of the text to be displayed with |
| font                           | Name of a registered font, or of a system font family such as "serif" or "monospace" |
| bold, italic                   | Bold or italic text; made artificially when the font has no such style |
| typeface                       | Typeface to be used to display the text content, used instead of font when set |
| alignment                      | Alignment of the center like Normal, Center, Opposite |
| underline                      | Should the text be underlined |
| strikethrough                  | Should the text be strikethrough |
| bulletSymbol                   | The character to be displayed for bullet content |


*__Sample__*:
~~~
simplyPdfDocument.text.write("Hello World", TextProperties().apply {
    textSize = 12
    textColor = "#000000"
    typeface = Typeface.DEFAULT
})
~~~


*__Styled text__*:
write() and TextCell take any CharSequence, so Android styled text can mix bold, italic, colors, sizes
and underlines in one paragraph, for example a SpannableStringBuilder with StyleSpan or
ForegroundColorSpan, or HtmlCompat.fromHtml("Total: <b>42</b>", HtmlCompat.FROM_HTML_MODE_COMPACT).
In JSON, a text entry or text cell can have "html" instead of "content".

## ListComposer
Draws bulleted, numbered, lettered and roman lists, with nested items. The markers are right aligned
in one column, so "9." and "10." end at the same place and the text of every item starts at the same
place; lines that wrap stay under the text. Items flow onto the next pages like text, and a marker
always stays with the first line of its item.
~~~
document.list.draw(listOf(
    ListItem("Prepare", listOf(ListItem("Gather the documents"), ListItem("Check the dates")),
        childType = ListType.LOWER_LETTER),
    ListItem(HtmlCompat.fromHtml("<b>Submit</b> the form", HtmlCompat.FROM_HTML_MODE_COMPACT)),
    ListItem("Wait", textProperties = TextProperties().apply { textColor = "#C62828" })
), ListProperties().apply {
    type = ListType.NUMBER
    textProperties = TextProperties().apply { textSize = 14 }
})
~~~
| Property      | Usage |
| ------------- | ----- |
| type          | BULLET, NUMBER, LOWER_LETTER, UPPER_LETTER, LOWER_ROMAN or UPPER_ROMAN; nested items use the same type unless their parent's childType is set |
| textProperties| Text properties of the items and markers, unless an item has its own |
| start         | Number of the first item; nested lists start at 1 |
| indent        | Space before the markers of the top level |
| itemSpacing   | Space between items, 4 by default |
| bulletSymbols | Bullets for each nesting level, "•", "◦" and "▪" by default |
| numberFormat  | Format of numbered markers, where {n} is the number, "{n}." by default, such as "({n})" |

A list can also go in a table cell with ListCell(items, listProperties, width).

In JSON, a "list" entry, or a "list" cell in a table, has the same properties in lower case, with
"listtype" for the type ("bullet", "number", "lowerletter", "upperletter", "lowerroman",
"upperroman"), "bullets" for the bullet symbols and "properties" for the text properties. An item is
a text, or an object with "content" or "html", its own "properties", and nested "items" with their
own "listtype":
~~~
{ "type" : "list", "listtype" : "number", "start" : 1, "properties" : { "size" : 14 },
  "items" : [ "Prepare", { "html" : "<b>Submit</b>", "listtype" : "lowerletter", "items" : [ "Online", "By post" ] } ] }
~~~

## Fonts
Fonts can be registered under a name, from a file, the app's assets, res/font or a Typeface, and text
uses one through the font property. Only the glyphs the document uses are embedded in the PDF, so
it looks the same in every PDF viewer, whether or not the font is installed there. TrueType and
OpenType fonts are supported, and complex scripts such as Bengali, Hindi or Arabic are laid out by
Android itself.
~~~
val document = SimplyPdf.with(context, File(context.filesDir, "invoice.pdf"))
    .font("brand", FontSource.FromAsset("fonts/Brand-Regular.ttf"))
    .font("signature", FontSource.FromFile(downloadedFontFile))
    .build()
// or later: document.fonts.register("heading", FontSource.FromResource(R.font.heading))

document.text.write("Invoice", TextProperties().apply { font = "brand"; textSize = 28; bold = true })
~~~
A font that cannot be loaded throws an IllegalArgumentException when it is registered. A name that is
not registered is looked up as a system font family. In styled text, a registered font is used by its
name in a TypefaceSpan or in HTML, such as `<font face="brand">`, on Android 9 and later.

In JSON, the "setup" entry names the fonts, a path starting with "/" or "file://" being a file and any
other path a file in assets. Text properties use them with "font", along with "bold" and "italic":
~~~
{ "page" : [ { "type" : "setup", "fonts" : { "brand" : "fonts/Brand-Regular.ttf" } } ],
  "contents" : [ { "type" : "text", "content" : "Invoice", "properties" : { "font" : "brand", "bold" : true } } ] }
~~~
A JSON font that cannot be loaded is skipped, and text using it gets the default font.

## ShapeComposer
ShapeComposer draws lines, rectangles (optionally with rounded corners), circles, ovals and polygons.
| Method/Properties                                               | Usage         |
| --------------------------------------------------------------- |-------------|
| draw(Shape, ShapeProperties, xMargin, yMargin)                  | Draws the shape at the current position, aligned across the page, and moves below it |
| drawAtPosition(Shape, ShapeProperties, x, y)                    | Draws the shape at a position on the page without moving the current position |

ShapeProperties has lineColor (null for no outline), lineWidth, fillColor (null for no fill) and
alignment. Shapes are Shape.Line, Shape.Rectangle, Shape.Circle, Shape.Oval and Shape.Polygon.
~~~
simplyPdfDocument.shape.draw(Shape.Rectangle(200f, 60f, cornerRadius = 12f), ShapeProperties().apply {
    fillColor = "#BBDEFB"
    alignment = Composer.Alignment.CENTER
})
~~~
In JSON: { "type" : "shape", "shape" : "rectangle", "width" : 200, "height" : 60, "radius" : 12,
"properties" : { "linecolor" : "#1565C0", "linewidth" : 2, "fillcolor" : "#BBDEFB", "alignment" : "center" } }.
"shape" can also be "line" ("length"), "circle" ("diameter" or "radius"), "oval" ("width", "height")
or "polygon" ("points" : [ [x, y], ... ]).

## ImageComposer
ImageComposer is used to perform bitmap rendering or draw operations on the document.
| Method/Properties                                               | Usage         |
| --------------------------------------------------------------- |-------------|
| drawBitmap(Bitmap, ImageProperties, xMargin, yMargin)           | Draws the bitmap with the given properties and margins. |
| drawFromUrl(String, Context, ImageProperties, xMargin, yMargin) | Downloads the image from the URL and draws the bitmap. This is a suspend function: it downloads on the IO dispatcher without blocking the calling thread, and draws the image before returning. |

xMargin by default is set to 0.
yMargin by default is set to 0.

*Sample*:
~~~
CoroutineScope(Dispatchers.Main).launch {
    simplyPdfDocument.image.drawFromUrl(url, context, ImageProperties())
    simplyPdfDocument.finish()
}
~~~

*Note*: The bitmap resource handling should be done by the caller. Any bitmaps received from outside the
library recycle() will not be called on them.

## ImageProperties
ImageProperties are used to assign various properties that are associated with the ImageComposer.
| Method/Properties              | Usage         |
| ------------------------------ |-------------|
| alignment                      | Alignment of the center like Start, Center, End |


*__Sample__*:
~~~
simplyPdfDocument.image.drawBitmap(bitmap, ImageProperties().apply {
    alignment = Composer.Alignment.START
})
~~~


## TableComposer
TableComposer is used to draw tables and show text and image contents inside it. It uses Cell objects
to render the contents. The library provides support for TextCell to draw texts and ImageCell to draw
bitmaps inside the table cell.
| Method/Properties                                               | Usage         |
| --------------------------------------------------------------- |-------------|
| draw(LinkedList<LinkedList<Cell>>)                              | Draws the cells in row and columns |

A row that does not fit in the space left on the page moves to the next page. A row taller than a page
is split across pages, starting in the space left on the current page, with the row's borders on each
part. It is split between lines of text, so only an image or a single line taller than a page is cut.

*__TextCell__*:
The TextCell encapsulates the TextComposer. It takes in the text content, the TextProperties and also the
width of the cell in pixels, or Cell.MATCH_PARENT for the usable page width.

*__ImageCell__*:
The ImageCell encapsulates the ImageComposer. It takes in the bitmap, the ImageProperties and also the
width of the cell in pixels, or Cell.MATCH_PARENT for the usable page width. A bitmap wider than the
cell is shrunk to fit between the cell's xMargin on both sides.

*__Merged cells__*:
A cell can cover several rows by setting its rowSpan. The rows below it leave out a cell at its
position; their cells are placed next to it. The content of a merged cell is aligned to the top, and
if it needs more room than the rows it covers, the last of those rows grows. Cells can already be
merged across columns by giving a cell the width of the columns it covers.
~~~
simplyPdfDocument.table.draw(listOf(
    listOf(TextCell("Fruit", props, third).apply { rowSpan = 2 },
        TextCell("Apple", props, third), TextCell("10", props, third)),
    listOf(TextCell("Banana", props, third), TextCell("5", props, third))
), TableProperties())
~~~
Rows joined by merged cells are kept together on a page, and split across pages like a single row
when they are taller than a page.

*__Column widths__*:
For rows that line up, take the widths from percentages with resolveRowWidths. The widths always add
up to exactly the page width, and columns starting at the same percentage start at the same point in
every row, so the borders of the table stay straight. Widths worked out by hand, such as
usablePageWidth / 3 three times, can fall a point short of a full width row.
~~~
val widths = simplyPdfDocument.table.resolveRowWidths(listOf(30, 70))
~~~

*Note*: A cell with a width of 0 or less is ignored, and a row left without any cells is not drawn.
A cell narrower than its xMargin on both sides has no room for its content, so it is drawn empty.

## TableProperties
TableProperties are used to assign various properties that are associated with the TableComposer.
| Method/Properties              | Usage         |
| ------------------------------ |-------------|
| borderColor                    | The color of the border lines used to draw the table |
| borderWidth                    | Thickness of the border lines. 0 (the default) draws hairlines; wider borders are centered on the cell edges, so cells keep their size |
| drawBorder                     | Whether to draw the border or not |
| borderStyle                    | Defines the process to draw border, like ALL, OUTER, INNER, HORIZONTAL and VERTICAL |
| align                          | Align the entire table to the left or center |


*__Sample__*:
~~~
val rows = LinkedList<LinkedList<Cell>>().apply {

    //Row - 1
    add(LinkedList<Cell>().apply {

        //Column - 1
        add(TextCell("Hello World", TextProperties().apply {
            textSize = 12
            textColor = "#000000"
        }, Cell.MATCH_PARENT))
    })

    //Row - 2
    add(LinkedList<Cell>().apply {

        //Column - 1
        add(TextCell("Text Cell", TextProperties().apply {
            textSize = 12
            textColor = "#000000"
        }, simplyPdfDocument.usablePageWidth/2))

        //Column - 2
        add(ImageCell(bitmap, ImageProperties(), simplyPdfDocument.usablePageWidth/2))
    })
}

simplyPdfDocument.table.draw(rows, TableProperties().apply {
    borderColor = "#000000"
    borderWidth = 1
    drawBorder = true
})
~~~


## Generating the PDF
Once all the content are written, the developer needs to be call finish() on SimplyPdfDocument.
~~~
simplyPdfDocument.finish();
~~~
This would generate the document in the given path.

## Generating from JSON
There is a defined structure which can be used to generate the PDF document. In here no Composers are required. The library does everything internally based on the JSON provided. Consider the below example:
~~~
{
    "page" : [
        {
            "type" : "setup",
            "margin" : {
                "start" : 125,
                "top" : 125,
                "end" : 125,
                "bottom" : 125
            },
            "backgroundcolor" : "#C8C8C8"
        },
        {
            "type" : "header",
            "contents" : [
                {
                    "type" : "text",
                    "content" : "Simplypdf",
                    "properties" : {
                        "size" : 24,
                        "color" : "#000000",
                        "underline" : false,
                        "strikethrough" : false,
                        "alignment" : "ALIGN_CENTER"
                    }
                },
                {
                    "type" : "text",
                    "content" : "Version 2.2",
                    "properties" : {
                        "size" : 20,
                        "color" : "#000000",
                        "underline" : true,
                        "strikethrough" : false,
                        "alignment" : "ALIGN_CENTER"
                    }
                }
            ]
        }
    ],
    "contents" : [
        {
            "type" : "text",
            "content" : "Simplypdf developed by Soumya Kanti Kar",
            "properties" : {
                "size" : 24,
                "color" : "#000000",
                "underline" : true,
                "strikethrough" : false
            }
        },
        {
            "type" : "image",
            "source" : "https://avatars0.githubusercontent.com/u/28639189?s=400&u=bd9a720624781e17b9caaa1489345274c07566ac&v=4"
        },
        {
            "type" : "text",
            "content" : "Source code published in GitHub",
            "properties" : {
                "size" : 20,
                "color" : "#000000",
                "underline" : true,
                "strikethrough" : false
            }
        },
        {
            "type" : "newpage"
        },
        {
            "type" : "space",
            "height" : 125
        },
        {
            "type" : "table",
            "contents" : [
                {
                    "row" : [
                        {
                            "type" : "text",
                            "content" : "Version",
                            "width" : 50,
                            "properties" : {
                                "size" : 24,
                                "color" : "#000000",
                                "underline" : true,
                                "strikethrough" : false
                            }
                        },
                        {
                            "type" : "text",
                            "content" : "2.2.0",
                            "width" : 50,
                            "properties" : {
                                "size" : 24,
                                "color" : "#000000",
                                "underline" : true,
                                "strikethrough" : false
                            }
                        }
                    ]
                },
                {
                    "row" : [
                        {
                            "type" : "text",
                            "content" : "Source Code Available in GitHub",
                            "width" : 100,
                            "properties" : {
                                "size" : 24,
                                "color" : "#000000",
                                "underline" : true,
                                "strikethrough" : false
                            }
                        }
                    ]
                },
                {
                    "row" : [
                        {
                            "type" : "image",
                            "source" : "https://avatars0.githubusercontent.com/u/28639189?s=400&u=bd9a720624781e17b9caaa1489345274c07566ac&v=4"
                        }
                    ]
                }
            ],
            "properties" : {
                "width" : 1,
                "color" : "#000000"
            }
        }
    ]
}
~~~

To use the above JSON to generate the PDF we need to just call:
~~~
val simplyPdfDocument = SimplyPdf.with(context,
        File(Environment.getExternalStorageDirectory().absolutePath + "/json_to_pdf.pdf"))
    .colorMode(DocumentInfo.ColorMode.COLOR)
    .paperSize(PrintAttributes.MediaSize.ISO_A4)
    .margin(Margin(start, top, end, bottom))
    .paperOrientation(DocumentInfo.Orientation.PORTRAIT)
    .build()

val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
    Log.e(MainActivity::class.java.simpleName, "JSON to PDF exception.", throwable)
}

CoroutineScope(Dispatchers.IO).launch(exceptionHandler) {
    SimplyPdf.usingJson(context, simplyPdfDocument, JSONStruct.payload)
    withContext(Dispatchers.Main) {
        Toast.makeText(context, "JSON to PDF Completed", Toast.LENGTH_SHORT).show()
    }
}
~~~  

This will generate the PDF with the provided JSON.

Both "page" and "contents" are optional. Without a "setup" entry in "page", the default page setup is
used. The "setup" entry can set the paper with "papersize": a name such as "A4", "A5", "LETTER" or
"LEGAL" (any PrintAttributes.MediaSize constant, such as "ISO_B5"), or { "width" : 100, "height" : 150 }
in millimetres. "orientation" is "portrait" or "landscape", and "colormode" is "color" or "mono".
They default to A4, portrait and color. A "footer" entry in "page" has "contents" like a table row; "{page}" in a cell's text is replaced with
the page number. In the "setup" entry, "backgroundcolor" is the color of the first page and "pagebackgroundcolor"
the color of every page. A "newpage" entry can have its own "backgroundcolor". Colors that are not
valid are ignored. The "setup" entry can also have a "metadata" object with the same properties as
DocumentMetadata, for example `"metadata" : { "title" : "Annual Report", "keywords" : [ "report" ] }`. A "properties" object can be left out of any entry to use the default properties. The same
example is available in [structure.json](structure.json).

### Cell widths in JSON
The "width" of a table cell is a percentage of the usable page width. It defaults to 100.
* A cell with a width of 0% or less is ignored.
* If the widths in a row add up to more than 100%, every cell in the row is shrunk in proportion so
  the row fits the page. For example 60% and 80% become about 43% and 57%.
* Each header entry is drawn on its own line, so a header entry above 100% is capped at 100%.
* A cell with "rowspan" covers that many rows, like rowSpan in code. The rows below leave it out,
  and its width counts towards their total, so a row's widths plus the merged cells above it add up
  to 100%.
