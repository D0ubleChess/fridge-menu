// 仅在标准样例测试库运行。用独立会话和唯一名称验证写入，结束时清理新增记录。
const assert = require("node:assert/strict");
const {randomUUID} = require("node:crypto");
const {test} = require("node:test");
const {chromium} = require("playwright");

const baseURL = process.env.FRIDGE_MENU_URL || "http://127.0.0.1:8081";
const credentials = {
    username: process.env.ADMIN_USERNAME || "admin",
    password: process.env.ADMIN_PASSWORD
};
const options = {skip: !credentials.password && "需要提供测试库的 ADMIN_PASSWORD"};

async function openAdmin(t, mobile = false) {
    const browser = await chromium.launch({channel: "chrome"});
    t.after(() => browser.close());
    const page = await browser.newPage({
        baseURL, viewport: mobile ? {width: 375, height: 812} : {width: 1366, height: 900}
    });
    page.setDefaultTimeout(7000);
    await page.goto("/admin");
    await page.getByLabel("用户名").fill(credentials.username);
    await page.getByLabel("密码").fill(credentials.password);
    await page.getByRole("button", {name: "登录后台"}).click();
    await page.getByRole("heading", {name: "菜谱管理"}).waitFor();
    return page;
}

async function csrf(page) {
    return page.locator('input[name="csrf"]').first().inputValue();
}

async function post(page, path, form) {
    return page.request.post(path, {form, maxRedirects: 0});
}

test("访客无法写入，登录轮换会话，退出后原会话失效", options, async t => {
    const browser = await chromium.launch({channel: "chrome"});
    t.after(() => browser.close());
    const page = await browser.newPage({baseURL});
    for (const section of ["recipes", "ingredients"]) {
        await page.goto("/admin/" + section);
        assert.equal(new URL(page.url()).pathname, "/admin/login");
        for (const action of ["new", "edit", "delete"]) {
            const response = await post(page, "/admin/" + section + "/" + action, {});
            assert.equal(response.status(), 401);
        }
    }
    const token = await csrf(page);
    const upload = await page.request.post("/admin/recipes/new", {
        multipart: {csrf: token, cover: {name: "a.jpg", mimeType: "image/jpeg", buffer: Buffer.from("x")}}
    });
    assert.equal(upload.status(), 401);
    const before = (await page.context().cookies()).find(cookie => cookie.name === "JSESSIONID");
    assert.ok(before.httpOnly);
    assert.equal(before.sameSite, "Lax");
    const denied = await post(page, "/admin/login", {...credentials, csrf: token, password: randomUUID()});
    assert.equal(denied.status(), 401);
    assert.match(await denied.text(), /用户名或密码错误/);
    assert.equal((await post(page, "/admin/login", {...credentials, csrf: token})).status(), 303);
    const after = (await page.context().cookies()).find(cookie => cookie.name === "JSESSIONID");
    assert.ok(after.value !== before.value);
    await page.goto("/admin/recipes");
    const signedInToken = await csrf(page);
    assert.ok(signedInToken !== token);
    assert.equal((await post(page, "/admin/ingredients/new", {csrf: token})).status(), 403);
    assert.equal((await post(page, "/admin/logout", {})).status(), 403);
    await page.getByRole("button", {name: "退出登录"}).click();
    await page.getByRole("heading", {name: "管理员登录"}).waitFor();
    assert.equal((await post(page, "/admin/recipes/new", {csrf: signedInToken})).status(), 401);
});

async function findRecord(page, kind, name) {
    await page.getByRole("searchbox").fill(name);
    await page.getByRole("button", {name: "搜索"}).click();
    const edit = page.getByRole("link", {name: "编辑" + name, exact: true});
    const url = new URL(await edit.getAttribute("href"), page.url());
    assert.equal(await page.locator(".records li").count(), 1);
    assert.equal(url.pathname, "/admin/" + kind + "/edit");
    return url.searchParams.get("id");
}

async function removeRecord(page, kind, id) {
    const path = "/admin/" + kind + "/delete?id=" + id;
    await page.goto(path);
    assert.equal((await post(page, path, {csrf: await csrf(page)})).status(), 303);
}

test("食材和菜谱增删改查，配料去重、关联保护及前台匹配同步", options, async t => {
    const page = await openAdmin(t, true);
    const suffix = randomUUID().slice(0, 8);
    const item = "测试菇" + suffix;
    const dish = "菌菇炒蛋" + suffix;
    let itemId, recipeId;
    try {
        await page.getByRole("link", {name: "食材管理"}).click();
        await page.getByRole("link", {name: "新增食材"}).click();
        await page.getByLabel("食材名称").fill("鸡蛋");
        await page.locator('[name="category"]').selectOption({label: "菌菇"});
        await page.getByRole("button", {name: "保存食材"}).click();
        await page.getByRole("alert").filter({hasText: "已存在"}).waitFor();
        assert.equal(await page.locator('[name="category"]').inputValue(), "菌菇");
        await page.getByLabel("食材名称").fill(item);
        await page.getByRole("button", {name: "保存食材"}).click();
        itemId = await findRecord(page, "ingredients", item);
        await page.getByRole("link", {name: "编辑" + item}).click();
        await page.getByLabel("食材名称").fill(item + "片");
        await page.getByRole("button", {name: "保存食材"}).click();
        await page.getByRole("status").filter({hasText: item + "片"}).waitFor();

        await page.getByRole("link", {name: "菜谱管理"}).click();
        await page.getByRole("link", {name: "新增菜谱"}).click();
        await page.getByLabel("菜名").fill(dish);
        await page.getByLabel("菜品分类").fill("家常菜");
        await page.getByLabel("用时").fill("10");
        await page.getByLabel("简介").fill("用少量油 <翻炒> & 调味");
        await page.getByLabel("分步做法").fill("洗净切片\n打散鸡蛋\n翻炒出锅");
        await page.locator('[name="ingredientId"]').selectOption("1");
        await page.locator('[name="amount"]').fill("2 个");
        await page.getByRole("button", {name: "添加食材"}).click();
        await page.locator('[name="ingredientId"]').last().selectOption("1");
        await page.locator('[name="amount"]').last().fill("90 克");
        await page.getByRole("button", {name: "保存菜谱"}).click();
        await page.getByRole("alert").filter({hasText: "合并重复行"}).waitFor();
        assert.equal(await page.getByLabel("菜名").inputValue(), dish);
        assert.equal(await page.locator('[name="amount"]').last().inputValue(), "90 克");
        assert.equal(await page.getByLabel("简介").inputValue(), "用少量油 <翻炒> & 调味");
        await page.locator('[name="ingredientId"]').last().selectOption(itemId);
        await page.getByRole("button", {name: "保存菜谱"}).click();
        recipeId = await findRecord(page, "recipes", dish);
        const matches = async () => (await page.request.get("/api/matches?ingredientId=1")).json();
        const match = (await matches()).almost.find(row => row.name === dish);
        assert.equal(match.missingIngredient.name, item + "片");
        const detailPath = "/recipes/detail?id=" + recipeId;
        const detail = await (await page.request.get(detailPath)).text();
        assert.match(detail, /90 克/);
        assert.match(detail, /&lt;翻炒&gt; &amp; 调味/);
        assert.match(detail, /洗净切片[\s\S]*打散鸡蛋[\s\S]*翻炒出锅/);

        const blocked = "/admin/ingredients/delete?id=" + itemId;
        await page.goto(blocked);
        await page.getByRole("link", {name: dish}).waitFor();
        assert.equal(await page.getByRole("button", {name: "确认删除"}).count(), 0);
        assert.equal((await post(page, blocked, {csrf: await csrf(page)})).status(), 409);
        await page.getByRole("link", {name: dish}).click();
        await page.locator("[data-remove]").last().click();
        await page.getByLabel("分步做法").fill("打散后炒熟");
        await page.getByRole("button", {name: "保存菜谱"}).click();
        await page.getByRole("status").filter({hasText: dish}).waitFor();
        assert.ok((await matches()).ready.some(row => row.name === dish));
        assert.match(await (await page.request.get(detailPath)).text(), /打散后炒熟/);

        await page.getByRole("link", {name: "删除" + dish}).click();
        await page.getByRole("heading").filter({hasText: dish}).waitFor();
        await page.getByRole("button", {name: "确认删除"}).click();
        await page.getByRole("status").filter({hasText: "已删除"}).waitFor();
        recipeId = null;
        assert.equal((await page.request.get(detailPath)).status(), 404);
        await removeRecord(page, "ingredients", itemId);
        itemId = null;
    } finally {
        if (recipeId) await removeRecord(page, "recipes", recipeId);
        if (itemId) await removeRecord(page, "ingredients", itemId);
    }
});

test("上传 JPEG、预览和取消、拒绝无效封面、更换 PNG 及删除清理", options, async t => {
    const page = await openAdmin(t);
    const dish = "封面测试" + randomUUID().slice(0, 8);
    const input = page.locator('input[name="cover"]');
    const preview = page.locator("#cover-preview");
    const saveDish = async () => {
        await page.getByRole("button", {name: "保存菜谱"}).click();
        await page.getByRole("status").filter({hasText: dish}).waitFor();
    };
    const getCover = async () => {
        const {ready} = await (await page.request.get("/api/matches?ingredientId=1")).json();
        return "/assets/covers/" + ready.find(row => row.name === dish).coverKey;
    };
    const jpeg = await (await page.request.get("/assets/covers/tomato-eggs.jpg")).body();
    await page.getByRole("link", {name: "新增菜谱"}).click();
    const png = await preview.screenshot({type: "png"});
    const initial = await preview.getAttribute("src");
    const first = {name: "原图.jpg", mimeType: "image/jpeg", buffer: jpeg};
    const second = {name: "新图.png", mimeType: "image/png", buffer: png};
    await input.setInputFiles(first);
    assert.match(await preview.getAttribute("src"), /^blob:/);
    await page.getByRole("button", {name: "取消选择"}).click();
    assert.equal(await preview.evaluate(img => new URL(img.src).pathname), initial);
    await page.getByLabel("菜名").fill(dish);
    await page.getByLabel("菜品分类").fill("家常菜");
    await page.getByLabel("用时").fill("8");
    await page.getByLabel("分步做法").fill("炒熟出锅");
    await page.locator('[name="ingredientId"]').selectOption("1");
    await page.locator('[name="amount"]').fill("1 个");
    await input.setInputFiles(first);
    await saveDish();
    const id = await findRecord(page, "recipes", dish);
    const edit = "/admin/recipes/edit?id=" + id;
    let oldKey, newKey;
    try {
        oldKey = await getCover();
        assert.match(oldKey, /^\/assets\/covers\/uploads\/[a-f0-9-]{36}\.jpg$/);
        assert.ok((await (await page.request.get(oldKey)).body()).equals(jpeg));
        await page.goto(edit);
        assert.equal(await preview.getAttribute("src"), oldKey);
        await page.getByLabel("简介").fill("保留原图");
        await saveDish();
        assert.equal(await getCover(), oldKey);

        const fields = {csrf: await csrf(page), name: dish, category: "家常菜", minutes: "10",
            summary: "保留表单内容", steps: "翻炒", ingredientId: "1", amount: "1 个"};
        for (const [buffer, code, reason] of [
            [Buffer.alloc(0), 400, "文件为空"],
            [Buffer.from("这不是图片"), 400, "JPEG 或 PNG"],
            [jpeg.subarray(0, 64), 400, "JPEG 或 PNG"],
            [jpeg.subarray(0, Math.floor(jpeg.length / 2)), 400, "JPEG 或 PNG"],
            [Buffer.alloc(5 * 1024 * 1024 + 1), 413, "5 MB"]
        ]) {
            const response = await page.request.post(edit, {
                multipart: {...fields, cover: {...first, buffer}}, maxRedirects: 0
            });
            assert.equal(response.status(), code);
            const html = await response.text();
            assert.ok(html.includes(reason) && html.includes("保留表单内容"));
            assert.equal(await getCover(), oldKey);
        }
        await page.goto(edit);
        assert.equal(await page.getByLabel("简介").inputValue(), "保留原图");
        await input.setInputFiles(second);
        await saveDish();
        newKey = await getCover();
        assert.match(newKey, /^\/assets\/covers\/uploads\/[a-f0-9-]{36}\.png$/);
        assert.equal((await page.request.get(oldKey)).status(), 404);
        const image = await page.request.get(newKey);
        assert.equal(image.headers()["content-type"], "image/png");
        assert.ok((await image.body()).equals(png));
        await page.goto("/recipes/detail?id=" + id);
        assert.equal(await page.locator(".recipe-intro img").getAttribute("src"), newKey);
        await page.goto("/");
        await page.evaluate(() => localStorage.setItem("fridge-menu.pantry", "[1]"));
        await page.reload();
        const matched = page.locator("#ready article").filter({hasText: dish}).locator("img");
        assert.equal(await matched.getAttribute("src"), newKey);
        await matched.evaluate(img => img.decode());
    } finally {
        await removeRecord(page, "recipes", id);
    }
    assert.equal((await page.request.get(newKey)).status(), 404);
    assert.equal((await page.request.get(initial)).status(), 200);
});
