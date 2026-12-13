import {readKitchen, updateKitchen, onKitchenChange} from "./pantry.js";

const list = document.getElementById("shopping-list");
if (list) {
    const template = document.getElementById("ingredient-rows");
    const rows = new Map([...template.content.querySelectorAll("li")].map(row =>
        [Number(row.dataset.ingredientId), row]));
    const panel = document.getElementById("shopping-panel");
    const empty = document.getElementById("empty-list");
    const completed = document.getElementById("completed-list");
    const feedback = document.getElementById("shopping-feedback");
    const home = document.querySelector(".return-home");

    function render(state, boughtLast = false) {
        feedback.textContent = "";
        completed.hidden = !boughtLast;
        home.hidden = boughtLast;
        if (!state) {
            panel.hidden = true;
            empty.hidden = true;
            feedback.textContent = "请允许浏览器使用本地存储，以查看购物清单。";
            return;
        }
        let retired = 0;
        const items = [...state.shopping].map(id => {
            if (rows.has(id)) return rows.get(id);
            const row = document.getElementById("retired-item").content.firstElementChild.cloneNode(true);
            row.dataset.ingredientId = id;
            retired++;
            return row;
        });
        list.replaceChildren(...items);
        panel.hidden = items.length === 0;
        empty.hidden = items.length > 0 || boughtLast;
        const count = document.getElementById("shopping-count");
        count.textContent = "待买 " + (items.length - retired) + " 种食材";
        if (retired) count.textContent += " · " + retired + " 种已下架";
    }

    list.addEventListener("click", async event => {
        const button = event.target.closest("button[data-action]");
        if (!button) return;
        const row = button.closest("li");
        const id = Number(row.dataset.ingredientId);
        const name = row.querySelector("strong").textContent;
        const bought = button.dataset.action === "buy";
        const index = [...list.children].indexOf(row);
        let removed = false;
        let state;
        try {
            state = await updateKitchen(({shopping, pantry}) => {
                removed = shopping.delete(id);
                if (removed && bought) pantry.add(id);
            });
        } catch {
            feedback.textContent = "清单保存失败，请检查浏览器存储后重试。";
            return;
        }
        const boughtLast = removed && bought && state.shopping.size === 0;
        render(state, boughtLast);
        if (boughtLast) {
            completed.querySelector("a").focus();
            return;
        }
        if (removed) feedback.textContent = name + (bought ? "已放入冰箱。" : "已从清单移除。");
        const next = list.children[index] ?? list.lastElementChild;
        const target = next?.querySelector('[data-action="' + button.dataset.action + '"]');
        (target ?? next?.querySelector("button") ?? home).focus();
    });

    render(readKitchen());
    onKitchenChange(() => render(readKitchen()));
}
