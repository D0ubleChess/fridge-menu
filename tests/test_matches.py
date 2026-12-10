"""对使用标准样例数据的运行实例执行只读接口验收。"""
import json
import os
import unittest
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import urlopen


def matches(*ingredient_ids):
    base = os.environ.get("FRIDGE_MENU_URL", "http://127.0.0.1:8081").rstrip("/")
    query = urlencode([("ingredientId", number) for number in ingredient_ids])
    with urlopen(f"{base}/api/matches?{query}", timeout=5) as response:
        return json.load(response)


class MatchTests(unittest.TestCase):
    def test_empty_fridge(self):
        self.assertEqual(matches(), {"ready": [], "almost": []})

    def test_equal_times_use_recipe_id(self):
        result = matches(1)
        self.assertEqual(result["ready"], [])
        self.assertEqual([row["id"] for row in result["almost"]], [3, 1, 11])

    def test_tomato_and_egg(self):
        result = matches(1, 2)
        self.assertEqual([row["name"] for row in result["ready"]], ["番茄炒蛋"])
        self.assertEqual([(row["id"], row["missingIngredient"]["name"]) for row in result["almost"]],
                         [(3, "青椒"), (11, "挂面"), (7, "豆腐"), (2, "挂面")])
        self.assertEqual(result, matches(2, 1, 2))

    def test_add_noodles(self):
        result = matches(1, 2, 3)
        self.assertEqual([row["id"] for row in result["ready"]], [1, 11, 2])
        self.assertEqual([row["id"] for row in result["almost"]], [3, 7])

    def test_full_fridge(self):
        result = matches(*range(1, 21))
        self.assertEqual(len(result["ready"]), 12)
        self.assertEqual(result["almost"], [])
        order = [(row["minutes"], row["id"]) for row in result["ready"]]
        self.assertEqual(order, sorted(order))

    def test_invalid_id(self):
        for invalid in ("番茄", 0, -1, 4294967296):
            with self.subTest(invalid=invalid), self.assertRaises(HTTPError) as failure:
                matches(invalid)
            self.assertEqual(failure.exception.code, 400)
            failure.exception.close()


if __name__ == "__main__":
    unittest.main()
