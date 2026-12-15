// 只读测试。每次从全新的浏览器会话出发，通过页面操作建立冰箱和购物清单。
const assert = require("node:assert/strict");
const {test} = require("node:test");
const {chromium} = require("playwright");

const baseURL = process.env.FRIDGE_MENU_URL || "http://127.0.0.1:8081";
const dish = "番茄鸡蛋面";

for (const mobile of [false, true]) {
    const device = mobile ? "手机" : "桌面";
    test(device + "从选菜到买齐后刷新，核对图册、详情和匹配结果", async t => {
        const browser = await chromium.launch({channel: "chrome"});
        t.after(() => browser.close());
        const page = await browser.newPage({
            baseURL, isMobile: mobile, hasTouch: mobile,
            viewport: mobile ? {width: 390, height: 844} : {width: 1280, height: 850}
        });
        page.setDefaultTimeout(8000);
        const errors = [];
        page.on("pageerror", error => errors.push(error.message));
        const press = target => mobile ? target.tap() : target.click();
        const button = name => page.getByRole("button", {name, exact: true});
        const link = name => page.getByRole("link", {name, exact: true});

        async function checkPage(label) {
            const overflow = await page.evaluate(() => document.documentElement.scrollWidth > innerWidth);
            assert.equal(overflow, false, label + "不应横向溢出");
            if (process.env.SCREENSHOT_DIR) {
                const path = process.env.SCREENSHOT_DIR + "/" + device + "-" + label + ".png";
                await page.screenshot({path, fullPage: true});
            }
        }

        async function readDish() {
            await page.getByRole("heading", {name: dish, exact: true}).waitFor();
            const image = page.locator(".recipe-intro img");
            await image.evaluate(el => el.decode());
            const steps = await page.locator(".step-list li").allTextContents();
            assert.ok(steps.length > 0 && steps.every(step => step.trim()));
            return {cover: await image.getAttribute("src"), steps};
        }

        await page.goto("/");
        assert.equal(await page.locator("#selected-count").textContent(), "0");
        await press(page.locator("#choose-link"));
        await press(button("鸡蛋"));
        await press(button("番茄"));
        await page.getByText("现在能做 1 道 · 只差一种 4 道").waitFor();
        assert.deepEqual(await page.locator("#ready h4").allTextContents(), ["番茄炒蛋"]);
        const card = page.locator("#almost article").filter({hasText: dish});
        assert.equal(await card.locator(".missing").textContent(), "缺 挂面");
        const cover = await card.locator("img").getAttribute("src");
        await checkPage("选菜匹配");

        await press(link(dish));
        const original = await readDish();
        assert.equal(original.cover, cover);
        await page.getByText("已有 2 种 · 还缺 1 种").waitFor();
        const noodles = page.locator(".portion-list li").filter({hasText: "挂面"});
        assert.equal(await noodles.locator(".amount").textContent(), "80 克");
        await checkPage("菜谱缺料");
        await press(button("将挂面加入清单"));
        await button("挂面已在清单").waitFor();
        await press(link("返回选菜结果"));
        await press(link("清汤鸡蛋面"));
        assert.ok(await button("挂面已在清单").isDisabled());
        await press(link("查看购物清单"));
        await page.getByText("待买 1 种食材").waitFor();
        assert.deepEqual(await page.locator("#shopping-list li strong").allTextContents(), ["挂面"]);
        await checkPage("购物清单");
        await press(button("标记挂面为已买到"));
        await page.getByText("都买齐了").waitFor();
        await checkPage("全部买齐");
        await press(page.locator("#completed-list a"));
        await page.getByText("现在能做 3 道 · 只差一种 2 道").waitFor();
        await page.reload();
        await page.getByText("现在能做 3 道 · 只差一种 2 道").waitFor();
        assert.deepEqual(await page.locator("#ready h4").allTextContents(),
            ["番茄炒蛋", "清汤鸡蛋面", dish]);
        await checkPage("刷新后匹配");
        await press(link(dish));
        assert.deepEqual(await readDish(), original);
        await page.getByText("食材已齐，可以开做").waitFor();
        await checkPage("食材已齐");
        await press(link("菜谱图册"));
        await page.getByRole("searchbox").fill("番茄");
        await page.getByLabel("菜品分类").selectOption({label: "面饭主食"});
        await press(button("查找菜谱"));
        await page.getByText("共 1 道菜谱").waitFor();
        assert.deepEqual(await page.locator(".recipe-link").allTextContents(), [dish]);
        await press(link(dish));
        assert.deepEqual(await readDish(), original);
        await press(link("返回菜谱图册"));
        await page.getByText("共 1 道菜谱").waitFor();
        assert.equal(await page.getByRole("searchbox").inputValue(), "番茄");
        assert.equal(await page.getByLabel("菜品分类").inputValue(), "面饭主食");
        await press(link("购物清单"));
        await page.getByText("清单是空的").waitFor();
        assert.deepEqual(errors, []);
    });
}
