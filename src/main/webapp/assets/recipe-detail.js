import {readKitchen, updateKitchen, onKitchenChange} from "./pantry.js";

const count = document.getElementById("pantry-count");
if (count) {
    const portions = [...document.querySelectorAll("[data-ingredient-id]")];
    const addMissing = document.getElementById("add-missing");
    const viewList = document.getElementById("view-list");
    const feedback = document.getElementById("list-feedback");

    function refresh(state) {
        feedback.textContent = "";
        if (!state) {
            count.textContent = "请允许浏览器使用本地存储，以查看缺料和购物清单。";
            return;
        }
        let available = 0;
        let unlisted = 0;
        for (const portion of portions) {
            const id = Number(portion.dataset.ingredientId);
            const present = state.pantry.has(id);
            const listed = state.shopping.has(id);
            if (present) available++;
            if (!present && !listed) unlisted++;
            const label = portion.querySelector(".pantry-state");
            label.hidden = false;
            label.textContent = present ? "已有" : "缺少";
            label.classList.toggle("present", present);
            const button = portion.querySelector(".add-item");
            button.hidden = present;
            button.disabled = listed;
            button.textContent = listed ? "已在清单" : "加入清单";
            const name = portion.querySelector("strong").textContent;
            button.setAttribute("aria-label", listed ? name + "已在清单" : "将" + name + "加入清单");
        }
        const missing = portions.length - available;
        count.textContent = missing ? "已有 " + available + " 种 · 还缺 " + missing + " 种" : "食材已齐，可以开做";
        addMissing.hidden = unlisted < 2;
        viewList.hidden = state.shopping.size === 0;
    }

    async function addToList(items) {
        const added = [];
        try {
            const state = await updateKitchen(({pantry, shopping}) => {
                for (const item of items) {
                    const id = Number(item.dataset.ingredientId);
                    if (pantry.has(id) || shopping.has(id)) continue;
                    shopping.add(id);
                    added.push(item.querySelector("strong").textContent);
                }
            });
            refresh(state);
            if (added.length) feedback.textContent = added.join("、") + "已加入购物清单。";
        } catch {
            feedback.textContent = "清单保存失败，请检查浏览器存储后重试。";
        }
    }

    for (const portion of portions) {
        portion.querySelector(".add-item").addEventListener("click", () => addToList([portion]));
    }
    addMissing.addEventListener("click", () => addToList(portions));
    refresh(readKitchen());
    onKitchenChange(() => refresh(readKitchen()));
}
