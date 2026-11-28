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
}