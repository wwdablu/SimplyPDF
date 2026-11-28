package com.wwdablu.soumya.simplypdfsample

object JSONStruct {

    const val payload = """
        {
            "page" : [
                {
                    "type" : "footer",
                    "contents" : [
                        { "type" : "text", "content" : "SimplyPDF JSON sample", "width" : 50, "properties" : { "size" : 10, "color" : "#555555" } },
                        { "type" : "text", "content" : "Page {page}", "width" : 50, "properties" : { "size" : 10, "color" : "#555555", "alignment" : "ALIGN_OPPOSITE" } }
                    ]
                },
            {
                "type" : "world"
            },
                {
                    "type" : "setup",
                    "margin" : {
                        "start" : 125,
                        "top" : 125,
                        "end" : 125,
                        "bottom" : 125
                    },
                    "backgroundcolor" : "#C8C8C8",
                    "metadata" : {
                        "title" : "SimplyPDF JSON sample (metadata from JSON)",
                        "author" : "Soumya Kanti Kar",
                        "subject" : "PDF generated from a JSON template",
                        "keywords" : [ "SimplyPDF", "JSON", "metadata" ],
                        "creator" : "SimplyPDF sample app"
                    }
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
                        },
                        {
                            "type" : "text",
                            "content" : "This 0% header entry is ignored",
                            "width" : 0,
                            "properties" : {
                                "size" : 20,
                                "color" : "#FF0000"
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
                },
                {
                    "type" : "space",
                    "height" : 25
                },
                {
                    "type" : "text",
                    "content" : "Cell widths in percent of the page width",
                    "properties" : {
                        "size" : 16,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "table",
                    "contents" : [
                        {
                            "row" : [
                                { "type" : "text", "content" : "30%", "width" : 30, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "70%", "width" : 70, "properties" : { "size" : 16 } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "40%", "width" : 40, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "60%", "width" : 60, "properties" : { "size" : 16 } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "25%", "width" : 25, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "25%", "width" : 25, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "50%", "width" : 50, "properties" : { "size" : 16 } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "60%", "width" : 60, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "40%", "width" : 40, "properties" : { "size" : 16 } }
                            ]
                        }
                    ],
                    "properties" : {
                        "width" : 1,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "space",
                    "height" : 25
                },
                {
                    "type" : "text",
                    "content" : "Rows adding up to more than 100% are scaled to fit",
                    "properties" : {
                        "size" : 16,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "table",
                    "contents" : [
                        {
                            "row" : [
                                { "type" : "text", "content" : "60% (of 140%)", "width" : 60, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "80% (of 140%)", "width" : 80, "properties" : { "size" : 16 } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "110% on its own", "width" : 110, "properties" : { "size" : 16 } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "No width (100%)", "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "No width (100%)", "properties" : { "size" : 16 } }
                            ]
                        }
                    ],
                    "properties" : {
                        "width" : 1,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "space",
                    "height" : 25
                },
                {
                    "type" : "text",
                    "content" : "Cells with 0% width are ignored",
                    "properties" : {
                        "size" : 16,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "table",
                    "contents" : [
                        {
                            "row" : [
                                { "type" : "text", "content" : "30%", "width" : 30, "properties" : { "size" : 16 } },
                                { "type" : "text", "content" : "0% (ignored)", "width" : 0, "properties" : { "size" : 16, "color" : "#FF0000" } },
                                { "type" : "text", "content" : "70%", "width" : 70, "properties" : { "size" : 16 } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "Row of only 0% (ignored)", "width" : 0, "properties" : { "size" : 16, "color" : "#FF0000" } }
                            ]
                        },
                        {
                            "row" : [
                                { "type" : "text", "content" : "100%, after the ignored row", "width" : 100, "properties" : { "size" : 16 } }
                            ]
                        }
                    ],
                    "properties" : {
                        "width" : 1,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "space",
                    "height" : 25
                },
                {
                    "type" : "text",
                    "content" : "A cell narrower than its margins is drawn empty",
                    "properties" : {
                        "size" : 16,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "table",
                    "contents" : [
                        {
                            "row" : [
                                { "type" : "text", "content" : "3%", "width" : 3, "properties" : { "size" : 16, "color" : "#FF0000" } },
                                { "type" : "text", "content" : "97%, next to a 3% cell that has no room for its text", "width" : 97, "properties" : { "size" : 16 } }
                            ]
                        }
                    ],
                    "properties" : {
                        "width" : 1,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "space",
                    "height" : 25
                },
                {
                    "type" : "text",
                    "content" : "Merged cells: \"rowspan\" (GitHub issue #47)",
                    "properties" : {
                        "size" : 16,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "table",
                    "contents" : [
                        {
                            "row" : [
                                {"type" : "text", "content" : "Column 1 merged over 3 rows", "width" : 16, "properties" : {"size" : 9}, "rowspan" : 3},
                                {"type" : "text", "content" : "C2 R1", "width" : 14, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "Column 3 merged over 3 rows", "width" : 9, "properties" : {"size" : 9}, "rowspan" : 3},
                                {"type" : "text", "content" : "Column 4 merged over 3 rows", "width" : 11, "properties" : {"size" : 9}, "rowspan" : 3},
                                {"type" : "text", "content" : "Column 5 merged over 3 rows", "width" : 11, "properties" : {"size" : 9}, "rowspan" : 3},
                                {"type" : "text", "content" : "C6 R1", "width" : 7, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C7 R1", "width" : 11, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C8 R1", "width" : 11, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C9 R1", "width" : 10, "properties" : {"size" : 9}}
                            ]
                        },
                        {
                            "row" : [
                                {"type" : "text", "content" : "C2 R2", "width" : 14, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C6 R2", "width" : 7, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C7 R2", "width" : 11, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C8 R2", "width" : 11, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C9 R2", "width" : 10, "properties" : {"size" : 9}}
                            ]
                        },
                        {
                            "row" : [
                                {"type" : "text", "content" : "C2 R3", "width" : 14, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C6 R3", "width" : 7, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C7 R3", "width" : 11, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C8 R3", "width" : 11, "properties" : {"size" : 9}},
                                {"type" : "text", "content" : "C9 R3", "width" : 10, "properties" : {"size" : 9}}
                            ]
                        }
                    ],
                    "properties" : {
                        "width" : 1,
                        "color" : "#000000"
                    }
                },
                {
                    "type" : "space",
                    "height" : 25
                },
                {
                    "type" : "text",
                    "html" : "Styled text from <b>html</b>: <i>italic</i>, <font color='#C62828'>red</font> and <u>underlined</u>.",
                    "properties" : { "size" : 14 }
                },
                {
                    "type" : "shape",
                    "shape" : "rectangle",
                    "width" : 200,
                    "height" : 50,
                    "radius" : 10,
                    "properties" : { "linecolor" : "#1565C0", "linewidth" : 2, "fillcolor" : "#BBDEFB", "alignment" : "center" }
                },
                {
                    "type" : "shape",
                    "shape" : "polygon",
                    "points" : [ [0, 60], [35, 0], [70, 60] ],
                    "properties" : { "linecolor" : null, "fillcolor" : "#E53935", "alignment" : "center" }
                }
            ]
        }
    """

    /** The JSON sets up the paper: A5 landscape with a light orange background on every page. */
    const val paperSetupPayload = """
        {
            "page" : [
                {
                    "type" : "setup",
                    "papersize" : "A5",
                    "orientation" : "landscape",
                    "colormode" : "color",
                    "margin" : { "start" : 20, "top" : 20, "end" : 20, "bottom" : 20 },
                    "pagebackgroundcolor" : "#FFF3E0",
                    "metadata" : { "title" : "A5 landscape from JSON", "creator" : "SimplyPDF sample app" }
                },
                {
                    "type" : "footer",
                    "contents" : [
                        { "type" : "text", "content" : "A5 landscape · Page {page}", "properties" : { "size" : 9, "color" : "#795548", "alignment" : "ALIGN_CENTER" } }
                    ]
                }
            ],
            "contents" : [
                { "type" : "text", "content" : "Paper set up in JSON", "properties" : { "size" : 22 } },
                { "type" : "text", "html" : "The <b>setup</b> entry picks the paper by name (<i>A5</i>), turns it to <i>landscape</i> and colors <font color='#E65100'>every page</font>. A custom size is given as a width and height in millimetres.", "properties" : { "size" : 14 } },
                { "type" : "space", "height" : 12 },
                { "type" : "text", "content" : "Sentence 1 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 2 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 3 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 4 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 5 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 6 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 7 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 8 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 9 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 10 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 11 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color. Sentence 12 of text that is longer than the page, so it continues on a page created automatically, which keeps the orange color.", "properties" : { "size" : 14 } },
                { "type" : "text", "content" : "Lists from JSON", "properties" : { "size" : 16, "bold" : true } },
                { "type" : "list", "listtype" : "number", "properties" : { "size" : 13 },
                  "items" : [ "Plain item", { "html" : "<b>Styled</b> item", "listtype" : "lowerletter", "items" : [ "Nested a", "Nested b" ] }, "Last item" ] },
                { "type" : "table", "contents" : [ { "row" : [
                    { "type" : "text", "content" : "A list in a table cell", "width" : 40, "properties" : { "size" : 13 } },
                    { "type" : "list", "width" : 60, "bullets" : [ "✓" ], "properties" : { "size" : 13 }, "items" : [ "Checked", "Also checked" ] } ] } ],
                  "properties" : { "width" : 1 } },
                { "type" : "newpage", "backgroundcolor" : "#E8F5E9" },
                { "type" : "text", "content" : "A new page with a background color of its own, from the newpage entry.", "properties" : { "size" : 16 } }
            ]
        }
    """

    /** Uses the "stamp" and "divider" types that TestCustomConvert adds with its own converters. */
    const val customConverterPayload = """
        {
            "page" : [ { "type" : "stamp", "text" : "DRAFT" } ],
            "contents" : [
                { "type" : "text", "content" : "Custom JSON converters", "properties" : { "size" : 22 } },
                { "type" : "text", "content" : "The red DRAFT stamp comes from a page converter, and the lines below from a composer converter for the \"divider\" type.", "properties" : { "size" : 14 } },
                { "type" : "divider", "color" : "#E53935", "thickness" : 3 },
                { "type" : "text", "content" : "Between two dividers", "properties" : { "size" : 14 } },
                { "type" : "divider", "color" : "#1565C0", "thickness" : 1 },
                { "type" : "text", "content" : "Types without a converter are skipped:", "properties" : { "size" : 14 } },
                { "type" : "unknown" }
            ]
        }
    """
}
