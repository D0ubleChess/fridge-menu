"""使用标准样例核对图册、详情和返回链接。"""
import os
import unittest
from html.parser import HTMLParser
from urllib.error import HTTPError
from urllib.parse import parse_qs, urlencode, urljoin, urlsplit
from urllib.request import urlopen


class Links(HTMLParser):
    def __init__(self, html):
        super().__init__()
        self.by_class = {}
        self.feed(html)

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "a" and "href" in attrs:
            for name in attrs.get("class", "").split():
                self.by_class.setdefault(name, []).append(attrs["href"])


class RecipePageTests(unittest.TestCase):
    base = os.getenv("FRIDGE_MENU_URL", "http://127.0.0.1:8081").rstrip("/") + "/"

    def read(self, path):
        with urlopen(urljoin(self.base, path), timeout=5) as response:
            return response.read().decode("utf-8")

    def test_catalog_and_shared_header(self):
        html = self.read("recipes")
        self.assertEqual(len(Links(html).by_class["recipe-link"]), 12)
        self.assertIn("按食材选菜", html)

    def test_filtered_round_trip(self):
        filters = {"q": "番茄", "category": "面饭主食"}
        html = self.read("recipes?" + urlencode(filters))
        detail_url, = Links(html).by_class["recipe-link"]
        detail = self.read(detail_url)
        self.assertIn("番茄鸡蛋面", detail)
        self.assertIn("80 克", detail)
        self.assertIn("按食材选菜", detail)
        back_url, = Links(detail).by_class["back-link"]
        self.assertEqual(parse_qs(urlsplit(back_url).query), {k: [v] for k, v in filters.items()})
        self.assertEqual(Links(self.read(back_url)).by_class["recipe-link"], [detail_url])

    def test_empty_search(self):
        for keyword in ("没有这道菜", "%", "_"):
            with self.subTest(keyword=keyword):
                html = self.read("recipes?" + urlencode({"q": keyword}))
                self.assertIn("没有找到符合条件的菜谱", html)
                self.assertNotIn("recipe-link", Links(html).by_class)

    def test_missing_recipe(self):
        for suffix in ("", "?id=abc", "?id=-1", "?id=900000"):
            with self.subTest(suffix=suffix), self.assertRaises(HTTPError) as failure:
                self.read("recipes/detail" + suffix)
            with failure.exception as response:
                self.assertEqual(response.code, 404)
                self.assertIn("没有找到这道菜", response.read().decode("utf-8"))


if __name__ == "__main__":
    unittest.main()
