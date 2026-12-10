const workspace = document.querySelector("#workspace");
if (workspace) startPicker(workspace);

function startPicker(root) {
    const byId = (id) => document.getElementById(id);
    const choices = Array.from(byId("choices").querySelectorAll("button"));
    const names = new Map(choices.map(button => [Number(button.dataset.id), button.textContent]));
    const storageKey = "fridge-menu.pantry";
    const picker = byId("picker");
    const compact = window.matchMedia("(max-width: 740px)");
    picker.open = !compact.matches;
    compact.addEventListener("change", event => { picker.open = !event.matches; });
    byId("choose-link").addEventListener("click", () => { picker.open = true; });

    function savedSelection() {
        try {
            const ids = JSON.parse(localStorage.getItem(storageKey));
            return new Set(Array.isArray(ids) ? ids.filter(id => names.has(id)) : []);
        } catch {
            return new Set();
        }
    }

    let selected = savedSelection();
    let activeRequest;

    function filterChoices() {
        const keyword = byId("search").value.trim();
        const category = byId("category").value;
        for (const button of choices) {
            button.hidden = !button.textContent.includes(keyword) ||
                (category !== "" && button.dataset.category !== category);
        }
        byId("no-ingredients").hidden = choices.some(button => !button.hidden);
    }
    byId("search").addEventListener("input", filterChoices);
    byId("category").addEventListener("change", filterChoices);

    function updateSelection() {
        selected = new Set([...selected].filter(id => names.has(id)));
        try {
            localStorage.setItem(storageKey, JSON.stringify([...selected]));
        } catch {
            // 浏览器禁止本地存储时仍可在当前页面选菜。
        }
        renderSelection();
    }

    function renderSelection() {
        byId("selected-count").textContent = selected.size;
        byId("clear").disabled = selected.size === 0;
        for (const button of choices) {
            button.setAttribute("aria-pressed", String(selected.has(Number(button.dataset.id))));
        }
        const tags = [...selected].map(id => {
            const button = document.createElement("button");
            button.type = "button";
            button.dataset.remove = id;
            button.textContent = names.get(id) + " ×";
            button.setAttribute("aria-label", "移除" + names.get(id));
            return button;
        });
        byId("selected-list").replaceChildren(...tags);
        refreshMatches();
    }

    byId("choices").addEventListener("click", event => {
        const button = event.target.closest("button[data-id]");
        if (!button) return;
        const id = Number(button.dataset.id);
        if (selected.has(id)) selected.delete(id);
        else selected.add(id);
        updateSelection();
    });
    byId("selected-list").addEventListener("click", event => {
        const button = event.target.closest("button[data-remove]");
        if (!button) return;
        selected.delete(Number(button.dataset.remove));
        updateSelection();
        (byId("selected-list").firstElementChild || byId("picker").querySelector("summary")).focus();
    });
    byId("clear").addEventListener("click", () => {
        selected.clear();
        updateSelection();
    });
    byId("sample-recipes").addEventListener("click", event => {
        const button = event.target.closest("button[data-ids]");
        if (!button) return;
        selected = new Set(button.dataset.ids.split(",").map(Number));
        updateSelection();
        byId("results-title").focus();
    });
    window.addEventListener("storage", event => {
        if (event.key === storageKey || event.key === null) {
            selected = savedSelection();
            renderSelection();
        }
    });
    byId("retry").addEventListener("click", refreshMatches);

    async function refreshMatches() {
        activeRequest?.abort();
        byId("empty-fridge").hidden = selected.size !== 0;
        byId("match-groups").hidden = true;
        byId("match-error").hidden = true;
        const status = byId("result-count");
        status.textContent = "";
        if (!selected.size) return;
        const request = new AbortController();
        activeRequest = request;
        status.textContent = "正在匹配…";
        const url = new URL(root.dataset.api, location.href);
        for (const id of selected) url.searchParams.append("ingredientId", id);
        try {
            const response = await fetch(url, {signal: request.signal});
            if (!response.ok) throw new Error("查询失败");
            const {ready, almost} = await response.json();
            if (request.signal.aborted) return;
            renderGroup("ready", ready, "还没有食材齐全的菜谱。");
            renderGroup("almost", almost, "没有只差一种食材的菜谱。");
            byId("match-groups").hidden = false;
            status.textContent = "现在能做 " + ready.length + " 道 · 只差一种 " + almost.length + " 道";
        } catch (error) {
            if (request.signal.aborted) return;
            status.textContent = "匹配失败";
            byId("match-error").hidden = false;
        }
    }

    function renderGroup(id, matches, emptyMessage) {
        const list = byId(id);
        byId(id + "-count").textContent = matches.length;
        if (!matches.length) {
            list.replaceChildren(textElement("p", "empty-group", emptyMessage));
            return;
        }
        list.replaceChildren(...matches.map(recipe => {
            const card = document.createElement("article");
            card.className = "recipe-card";
            const image = document.createElement("img");
            image.src = root.dataset.covers + encodeURIComponent(recipe.coverKey);
            image.alt = "";
            image.loading = "lazy";
            const body = document.createElement("div");
            body.className = "card-body";
            body.append(textElement("p", "meta", recipe.category + " · " + recipe.minutes + " 分钟"),
                textElement("h4", "", recipe.name));
            if (recipe.missingIngredient) {
                body.append(textElement("span", "missing", "缺 " + recipe.missingIngredient.name));
            }
            card.append(image, body);
            return card;
        }));
    }

    function textElement(tag, className, text) {
        const element = document.createElement(tag);
        element.className = className;
        element.textContent = text;
        return element;
    }
    renderSelection();
}
