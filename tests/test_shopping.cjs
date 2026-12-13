// 使用标准样例和独立浏览器会话，验证购物清单与冰箱的联动。
const assert = require("node:assert/strict");
const {test} = require("node:test");
const {chromium} = require("playwright");

const base = (process.env.FRIDGE_MENU_URL || "http://127.0.0.1:8081").replace(/\/$/, "");

async function newSession(t) {
    const browser = await chromium.launch({channel: "chrome"});
    t.after(() => browser.close());
    return browser.newContext();
}

test("两道菜共用一份挂面，移除只影响清单，买到后同步匹配结果", async t => {
    const context = await newSession(t);
    const home = await context.newPage();
    const detail = await context.newPage();
    const shopping = await context.newPage();
    const items = shopping.locator("#shopping-list li strong");

    await home.goto(base + "/");
    // 兼容只有冰箱 ID 数组的旧版数据。
    await home.evaluate(() => localStorage.setItem("fridge-menu.pantry", "[1,2]"));
    await home.reload();
    await home.getByText("现在能做 1 道 · 只差一种 4 道").waitFor();
    await shopping.goto(base + "/shopping-list");
    await shopping.getByText("清单是空的").waitFor();

    const noodles = home.getByRole("link", {name: "番茄鸡蛋面", exact: true});
    await detail.goto(new URL(await noodles.getAttribute("href"), home.url()).href);
    await detail.getByRole("button", {name: "将挂面加入清单"}).click();
    await shopping.getByText("待买 1 种食材").waitFor();
    await detail.goto(base + "/recipes/detail?id=11");
    assert.equal(await detail.getByRole("button", {name: "挂面已在清单"}).isDisabled(), true);
    await shopping.reload();
    assert.deepEqual(await items.allTextContents(), ["挂面"]);

    await shopping.getByRole("button", {name: "移除挂面"}).click();
    await shopping.getByText("清单是空的").waitFor();
    await detail.getByRole("button", {name: "将挂面加入清单"}).click();
    await shopping.getByText("待买 1 种食材").waitFor();
    assert.equal(await home.locator("#selected-count").textContent(), "2");
    await shopping.getByRole("button", {name: "标记挂面为已买到"}).click();
    await shopping.getByText("都买齐了").waitFor();
    await detail.getByText("食材已齐，可以开做").waitFor();
    await home.getByText("现在能做 3 道 · 只差一种 2 道").waitFor();
    await shopping.getByRole("link", {name: "返回选菜"}).click();
    await shopping.reload();
    await shopping.getByText("现在能做 3 道 · 只差一种 2 道").waitFor();
    assert.deepEqual(await shopping.locator("#ready h4").allTextContents(),
        ["番茄炒蛋", "清汤鸡蛋面", "番茄鸡蛋面"]);
});

test("批量只加入缺料，首页勾选后移出待买项", async t => {
    const context = await newSession(t);
    const home = await context.newPage();
    const detail = await context.newPage();
    await home.goto(base + "/");
    await home.getByRole("button", {name: "鸡蛋", exact: true}).click();
    await home.getByText("现在能做 0 道 · 只差一种 3 道").waitFor();
    await detail.goto(base + "/recipes/detail?id=2");
    await detail.getByRole("button", {name: "加入全部缺料"}).click();
    await detail.getByRole("link", {name: "查看购物清单"}).click();
    const items = detail.locator("#shopping-list li strong");
    await detail.getByText("待买 2 种食材").waitFor();
    assert.deepEqual(await items.allTextContents(), ["番茄", "挂面"]);
    await home.getByRole("button", {name: "番茄", exact: true}).click();
    await detail.getByText("待买 1 种食材").waitFor();
    assert.deepEqual(await items.allTextContents(), ["挂面"]);
});

test("下架项可移除，保存失败时购物清单和冰箱都保留原值", async t => {
    const context = await newSession(t);
    const page = await context.newPage();
    await page.goto(base + "/");
    await page.evaluate(() => localStorage.setItem("fridge-menu.pantry",
        JSON.stringify({pantry: [1, 2], shopping: [999, 3]})));
    await page.goto(base + "/shopping-list");
    await page.getByRole("button", {name: "移除已下架的食材"}).click();
    await page.getByText("待买 1 种食材", {exact: true}).waitFor();
    assert.deepEqual(await page.locator("#shopping-list li strong").allTextContents(), ["挂面"]);
    await page.evaluate(() => {
        Storage.prototype.setItem = () => { throw new DOMException("存储空间不足", "QuotaExceededError"); };
    });
    await page.getByRole("button", {name: "标记挂面为已买到"}).click();
    await page.getByText("清单保存失败，请检查浏览器存储后重试。").waitFor();
    await page.reload();
    const saved = await page.evaluate(() => JSON.parse(localStorage.getItem("fridge-menu.pantry")));
    assert.deepEqual(saved, {pantry: [1, 2], shopping: [3]});
    assert.deepEqual(await page.locator("#shopping-list li strong").allTextContents(), ["挂面"]);
});
