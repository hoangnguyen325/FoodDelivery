from processors.data_extractor import extract_data

html = """
<html>
<head>
    <title>Phở bò đặc biệt</title>
    <meta property="og:image" content="https://example.com/pho.jpg">
    <meta name="description" content="Phở bò Hà Nội">
</head>
<body>
    <h1>Phở bò đặc biệt</h1>
    <p>Giá: 55.000đ</p>
    <img src="https://example.com/pho.jpg">
</body>
</html>
"""

result = extract_data(html, "https://example.com/pho")
print(result)
