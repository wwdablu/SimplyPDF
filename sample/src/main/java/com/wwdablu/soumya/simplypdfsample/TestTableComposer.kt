package com.wwdablu.soumya.simplypdfsample

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.text.Layout
import com.bumptech.glide.Glide
import com.wwdablu.soumya.simplypdf.composers.Composer
import com.wwdablu.soumya.simplypdf.composers.properties.ImageProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TableProperties
import com.wwdablu.soumya.simplypdf.composers.properties.TextProperties
import com.wwdablu.soumya.simplypdf.composers.properties.cell.Cell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.ImageCell
import com.wwdablu.soumya.simplypdf.composers.properties.cell.TextCell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

class TestTableComposer(context: Context) : CommonActions(context) {

    init {
        createSimplyPdfDocument()
        CoroutineScope(Dispatchers.Main).launch {
            testTableComposer()
        }
    }

    private suspend fun testTableComposer() {

        val properties = TableProperties().apply {
            borderColor = "#000000"
            borderWidth = 1
        }
        val textProperties = TextProperties().apply {
            textColor = "#000000"
            textSize = 16
            alignment = Layout.Alignment.ALIGN_NORMAL
        }

        testTableBorders()
        testTableAlignment()
        simplyPdfDocument.insertEmptySpace(32)

        val rows = LinkedList<LinkedList<Cell>>()
        simplyPdfDocument.text.write("Table with text data", textProperties)

        /*
         * This will add a table with 1 column and N rows
         */
        LinkedList<Cell>().apply {
            add(TextCell("Row - 1", textProperties, simplyPdfDocument.usablePageWidth))
            rows.add(this)
        }

        LinkedList<Cell>().apply {
            add(TextCell("Row - 2", textProperties, simplyPdfDocument.usablePageWidth))
            rows.add(this)
        }

        LinkedList<Cell>().apply {
            add(TextCell("Row - 3", textProperties, simplyPdfDocument.usablePageWidth))
            rows.add(this)
        }

        /*
         * This will add a table with 2 equal width column and N rows
         */
        val halfWidth = simplyPdfDocument.usablePageWidth / 2

        //Widths from percentages that add up to exactly the page width, so these rows end where
        //the full width rows above end
        val halves = simplyPdfDocument.table.resolveRowWidths(listOf(50, 50))
        LinkedList<Cell>().apply {
            textProperties.alignment = Layout.Alignment.ALIGN_NORMAL
            add(TextCell("R1 C1", textProperties, halves[0]))
            add(TextCell("R1 C2", textProperties, halves[1]))
            rows.add(this)
        }

        LinkedList<Cell>().apply {
            textProperties.alignment = Layout.Alignment.ALIGN_CENTER
            add(TextCell("R2 C1", textProperties, halves[0]))
            add(TextCell("R2 C2", textProperties, halves[1]))
            rows.add(this)
        }

        LinkedList<Cell>().apply {
            textProperties.alignment = Layout.Alignment.ALIGN_OPPOSITE
            add(TextCell("R3 C1", textProperties, halves[0]))
            add(TextCell("R3 C2", textProperties, halves[1]))
            rows.add(this)
        }

        textProperties.alignment = Layout.Alignment.ALIGN_NORMAL

        /*
         * This will add a table with 3 different width column and N rows
         */
        val row4 = simplyPdfDocument.table.resolveRowWidths(listOf(50, 25, 25))
        LinkedList<Cell>().apply {
            add(TextCell("R4 C1", textProperties, row4[0]))
            add(TextCell("R4 C2", textProperties, row4[1]))
            add(TextCell("R4 C3", textProperties, row4[2]))
            rows.add(this)
        }

        val row5 = simplyPdfDocument.table.resolveRowWidths(listOf(25, 50, 25))
        LinkedList<Cell>().apply {
            add(TextCell("R5 C1", TextProperties(), row5[0]))
            add(TextCell("R5 C2", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_CENTER }, row5[1]))
            add(TextCell("R5 C3", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_OPPOSITE }, row5[2]))
            rows.add(this)
        }

        simplyPdfDocument.table.draw(rows, properties)


        // ---- New page --- Tests images inside cell


        /*
         * This will add bitmap and image to the table along with text as description
         */
        simplyPdfDocument.newPage()
        simplyPdfDocument.text.write("Drawing bitmaps inside tables", textProperties)
        rows.clear()

        val redBmp = Bitmap.createBitmap(200, 100, Bitmap.Config.RGB_565).apply {
            eraseColor(Color.RED)
        }
        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(redBmp, ImageProperties(), halfWidth))
            add(TextCell("This is a red bitmap, start aligned", TextProperties().apply {
                textSize = 16 }, halfWidth))
        })

        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(redBmp, ImageProperties().apply { alignment = Composer.Alignment.CENTER }, halfWidth))
            add(TextCell("This is a red bitmap, center aligned", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_CENTER
                textSize = 16
            }, halfWidth))
        })

        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(redBmp, ImageProperties().apply { alignment = Composer.Alignment.END }, halfWidth))
            add(TextCell("This is a red bitmap, end aligned", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_OPPOSITE
                textSize = 16
            }, halfWidth))
        })

        // Uneven cell margins: the image should sit 40px in from the cell's side borders
        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(redBmp, ImageProperties(), halfWidth).apply {
                xMargin = 40
                yMargin = 4
            })
            add(TextCell("Red bitmap, start aligned, xMargin 40, yMargin 4", TextProperties().apply {
                textSize = 16 }, halfWidth))
        })

        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(redBmp, ImageProperties().apply { alignment = Composer.Alignment.END }, halfWidth).apply {
                xMargin = 40
                yMargin = 4
            })
            add(TextCell("Red bitmap, end aligned, xMargin 40, yMargin 4", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_OPPOSITE
                textSize = 16
            }, halfWidth))
        })

        val greenBmp = Bitmap.createBitmap(simplyPdfDocument.usablePageWidth,
            500, Bitmap.Config.RGB_565).apply {
            eraseColor(Color.GREEN)
        }
        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(greenBmp, ImageProperties(), halfWidth))
            add(TextCell("This is a green bitmap, which has been shrunk to fit within cell", TextProperties().apply {
                textSize = 32 }, halfWidth))
        })

        // A bitmap wider than its cell is shrunk to fit, so it should stay inside the cell
        // whatever the alignment
        val blueBmp = Bitmap.createBitmap(600, 150, Bitmap.Config.RGB_565).apply {
            eraseColor(Color.BLUE)
        }
        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(blueBmp, ImageProperties().apply { alignment = Composer.Alignment.CENTER }, halfWidth))
            add(TextCell("Wide blue bitmap, shrunk to fit, center aligned", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_CENTER
                textSize = 16
            }, halfWidth))
        })

        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(blueBmp, ImageProperties().apply { alignment = Composer.Alignment.END }, halfWidth))
            add(TextCell("Wide blue bitmap, shrunk to fit, end aligned", TextProperties().apply {
                alignment = Layout.Alignment.ALIGN_OPPOSITE
                textSize = 16
            }, halfWidth))
        })

        simplyPdfDocument.table.draw(rows, properties)
        redBmp.recycle()
        greenBmp.recycle()
        blueBmp.recycle()

        //Try to fit a bit image within a small table
        rows.clear()
        val bigImage = withContext(Dispatchers.IO) {
            Glide.with(context)
                .asBitmap()
                .load("https://avatars0.githubusercontent.com/u/28639189?s=400&u=bd9a720624781e17b9caaa1489345274c07566ac&v=4")
                .timeout(30 * 1000)
                .submit()
                .get()
        }

        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(bigImage, ImageProperties(), halfWidth/3))
        })

        rows.add(LinkedList<Cell>().apply {
            add(ImageCell(bigImage, ImageProperties(), Cell.MATCH_PARENT))
        })

        simplyPdfDocument.table.draw(rows, properties)

        testTallTableRow()
        testMergedCells()
        finishDoc()
    }

    /**
     * A row taller than a page is split across pages, between lines of its text. The sentences are
     * numbered so that it is easy to check that no line is lost or repeated at a page break.
     */
    private fun testTallTableRow() {

        simplyPdfDocument.newPage()
        val textProperties = TextProperties().apply {
            textColor = "#000000"
            textSize = 14
        }
        simplyPdfDocument.text.write("Table with a row taller than a page", textProperties)

        val labelWidth = simplyPdfDocument.usablePageWidth / 4
        val textWidth = simplyPdfDocument.usablePageWidth - labelWidth
        val rows = listOf(
            listOf(TextCell("Item", textProperties, labelWidth),
                TextCell("Description", textProperties, textWidth)),
            listOf(TextCell("Tall row", textProperties, labelWidth),
                TextCell((1..150).joinToString(" ") { "Sentence $it of the tall cell." },
                    textProperties, textWidth)),
            listOf(TextCell("Next row", textProperties, labelWidth),
                TextCell("The row after the tall row", textProperties, textWidth))
        )

        simplyPdfDocument.table.draw(rows, TableProperties().apply {
            borderColor = "#000000"
            borderWidth = 1
        })
    }

    /**
     * Cells merged vertically with rowSpan, as asked for in GitHub issue #47. The rows below a
     * merged cell leave out a cell at its position.
     */
    private fun testMergedCells() {

        simplyPdfDocument.newPage()
        val title = TextProperties().apply {
            textColor = "#000000"
            textSize = 14
        }
        val small = TextProperties().apply {
            textColor = "#000000"
            textSize = 9
        }

        //The table from the issue: columns 1, 3, 4 and 5 merged over three rows
        simplyPdfDocument.text.write("Merged cells with rowSpan (GitHub issue #47)", title)
        val widths = simplyPdfDocument.table.resolveRowWidths(listOf(16, 14, 9, 11, 11, 7, 11, 11, 10))
        val merged = setOf(0, 2, 3, 4)
        fun row(number: Int) = widths.indices
            .filter { number == 1 || it !in merged }
            .map { column ->
                if (column in merged) {
                    TextCell("Column ${column + 1} merged over 3 rows", small, widths[column]).apply { rowSpan = 3 }
                } else {
                    TextCell("C${column + 1} R$number", small, widths[column])
                }
            }
        simplyPdfDocument.table.draw(listOf(row(1), row(2), row(3)), TableProperties())

        //A merged cell with more text than its rows have room for: the last row it covers grows
        simplyPdfDocument.insertEmptySpace(24)
        simplyPdfDocument.text.write("A merged cell taller than the rows it covers", title)
        val third = simplyPdfDocument.usablePageWidth / 3
        simplyPdfDocument.table.draw(listOf(
            listOf(TextCell("Category", title, third), TextCell("Item", title, third), TextCell("Price", title, third)),
            listOf(TextCell("Fruit. This description is longer than the two rows next to it, " +
                    "so the last of those rows grows to make room for it.", title, third).apply { rowSpan = 2 },
                TextCell("Apple", title, third), TextCell("10", title, third)),
            listOf(TextCell("Banana", title, third), TextCell("5", title, third)),
            listOf(TextCell("Vegetables", title, third).apply { rowSpan = 2 },
                TextCell("Carrot", title, third), TextCell("4", title, third)),
            listOf(TextCell("Potato", title, third), TextCell("3", title, third))
        ), TableProperties())
    }

    private fun testTableBorders() {

        val properties = TableProperties().apply {
            borderColor = "#000000"
            borderWidth = 1
            borderStyle = TableProperties.BORDER_INNER
        }
        val textProperties = TextProperties().apply {
            textColor = "#000000"
            textSize = 16
            alignment = Layout.Alignment.ALIGN_NORMAL
        }

        val rows = LinkedList<LinkedList<Cell>>()

        val halfWidth = simplyPdfDocument.usablePageWidth / 2
        rows.add(LinkedList<Cell>().apply {
            add(TextCell("Name", textProperties, halfWidth))
            add(TextCell("Soumya Kanti Kar", textProperties, halfWidth))
        })

        rows.add(LinkedList<Cell>().apply {
            add(TextCell("Developed", textProperties, halfWidth))
            add(TextCell("SimplyPdf", textProperties, halfWidth))
        })

        simplyPdfDocument.run {
            properties.borderStyle = TableProperties.BORDER_INNER
            text.write("Table Inner Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            properties.borderStyle = TableProperties.BORDER_OUTER
            text.write("Table Outer Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            properties.borderStyle = TableProperties.BORDER_HORIZONTAL
            text.write("Table Horizontal Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            properties.borderStyle = TableProperties.BORDER_VERTICAL
            text.write("Table Vertical Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            properties.borderStyle = TableProperties.BORDER_ALL
            text.write("Table All Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            properties.borderStyle = TableProperties.BORDER_OUTER or TableProperties.BORDER_INNER
            text.write("Table Outer + Inner Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            properties.borderStyle = TableProperties.BORDER_OUTER or TableProperties.BORDER_HORIZONTAL
            text.write("Table Outer + Horizontal Border:", textProperties)
            table.draw(rows, properties)
            insertEmptySpace(16)

            //borderWidth sets the thickness of the lines in points; 0 draws hairlines
            text.write("Table All Border, 4 points wide and blue:", textProperties)
            table.draw(rows, TableProperties().apply {
                borderColor = "#1565C0"
                borderWidth = 4
                borderStyle = TableProperties.BORDER_ALL
            })
            insertEmptySpace(16)
        }
    }

    private fun testTableAlignment() {

        simplyPdfDocument.insertEmptySpace(16)

        val properties = TableProperties().apply {
            borderColor = "#000000"
            borderWidth = 1
            align = TableProperties.ALIGN_LEFT
        }
        val textProperties = TextProperties().apply {
            textColor = "#000000"
            textSize = 16
            alignment = Layout.Alignment.ALIGN_NORMAL
        }

        simplyPdfDocument.text.write("Testing table left alignment", textProperties)

        val rows = LinkedList<LinkedList<Cell>>()

        val halfWidth = simplyPdfDocument.usablePageWidth / 2
        val qrtWidth = halfWidth / 2
        rows.add(LinkedList<Cell>().apply {
            add(TextCell("Name", textProperties, qrtWidth))
            add(TextCell("Soumya Kanti Kar", textProperties, qrtWidth))
        })

        simplyPdfDocument.table.draw(rows, properties)

        simplyPdfDocument.text.write("Testing table center alignment with outer border", textProperties)
        properties.align = TableProperties.ALIGN_CENTER
        properties.borderStyle = TableProperties.BORDER_OUTER
        simplyPdfDocument.table.draw(rows, properties)
    }
}