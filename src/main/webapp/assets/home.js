import {readKitchen, updateKitchen, onKitchenChange} from "./pantry.js";

const workspace = document.querySelector("#workspace");
if (workspace) startPicker(workspace);

function startPicker(root) {
    const byId = (id) => document.getElementById(id);
    const choices = Array.from(byId("choices").querySelectorAll("button"));
    const names = new Map(choices.map(button => [Number(button.dataset.id), button.textContent]));
    const picker = byId("picker");
    const compact = window.matchMedia("(max-width: 740px)");
    picker.open = !compact.matches;
    compact.addEventListener("change", event => { picker.open = !event.matches; });
    byId("choose-link").addEventListener("click", () => { picker.open = true; });

    function knownIds(ids) {
        return new Set([...ids].filter(id => names.has(id)));
    }

    let selected = knownIds(readKitchen()?.pantry ?? []);
    let activeRequest;
    let pendingEdits = 0;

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

    async function updateSelection(edit) {
        // 先响应点选，待各标签的写入排完队后再核对冰箱。
        edit(selected);
        renderSelection();
        pendingEdits++;
        try {
            await updateKitchen(({pantry}) => edit(pantry));
            byId("save-warning").hidden = true;
        } catch {
            // 禁止本地存储时，仍能在当前页面选菜。
            byId("save-warning").hidden = false;
        } finally {
            pendingEdits--;
        }
        if (byId("save-warning").hidden) syncSelection();
    }

    function syncSelection() {
        if (pendingEdits) return;
        const state = readKitchen();
        if (!state) return;
        const next = knownIds(state.pantry);
        if (selected.size === next.size && [...next].every(id => selected.has(id))) return;
        selected = next;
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
        const remove = selected.has(id);
        updateSelection(pantry => remove ? pantry.delete(id) : pantry.add(id));
    });
    byId("selected-list").addEventListener("click", event => {
        const button = event.target.closest("button[data-remove]");
        if (!button) return;
        updateSelection(pantry => pantry.delete(Number(button.dataset.remove)));
        (byId("selected-list").firstElementChild || byId("picker").querySelector("summary")).focus();
    });
    byId("clear").addEventListener("click", () => {
        updateSelection(pantry => pantry.clear());
    });
    byId("sample-recipes").addEventListener("click", event => {
        const button = event.target.closest("button[data-ids]");
        if (!button) return;
        updateSelection(pantry => {
            pantry.clear();
            for (const id of button.dataset.ids.split(",")) pantry.add(Number(id));
        });
        byId("results-title").focus();
    });
    onKitchenChange(syncSelection);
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
            image.src = root.dataset.covers + recipe.coverKey.split("/").map(encodeURIComponent).join("/");
            image.alt = "";
            image.loading = "lazy";
            const body = document.createElement("div");
            body.className = "card-body";
            const url = new URL(root.dataset.detail, location.href);
            url.searchParams.set("id", recipe.id);
            url.searchParams.set("from", "home");
            const link = textElement("a", "recipe-link", recipe.name);
            link.href = url.href;
            const title = document.createElement("h4");
            title.append(link);
            body.append(textElement("p", "meta", recipe.category + " · " + recipe.minutes + " 分钟"), title);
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
