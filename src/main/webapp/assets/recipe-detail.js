import {readPantry, onPantryChange} from "./pantry.js";

const count = document.getElementById("pantry-count");
if (count) {
    const portions = document.querySelectorAll("[data-ingredient-id]");
    function refresh() {
        const selected = readPantry();
        let available = 0;
        for (const portion of portions) {
            const present = selected.has(Number(portion.dataset.ingredientId));
            if (present) available++;
            const state = portion.querySelector(".pantry-state");
            state.hidden = false;
            state.textContent = present ? "已有" : "缺少";
            state.classList.toggle("present", present);
        }
        const missing = portions.length - available;
        count.textContent = missing ? "已有 " + available + " 种 · 还缺 " + missing + " 种" : "食材已齐，可以开做";
    }
    refresh();
    onPantryChange(refresh);
}
