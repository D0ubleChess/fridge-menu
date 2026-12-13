const storageKey = "fridge-menu.pantry";

function ingredientIds(values) {
    if (!Array.isArray(values)) return new Set();
    return new Set(values.filter(id => Number.isSafeInteger(id) && id > 0));
}

export function readKitchen() {
    let data;
    try {
        data = JSON.parse(localStorage.getItem(storageKey));
    } catch (error) {
        if (!(error instanceof SyntaxError)) return null;
    }
    // 旧版只保存冰箱食材的 ID 数组，首次操作时再写入新格式。
    const pantry = ingredientIds(Array.isArray(data) ? data : data?.pantry);
    const shopping = ingredientIds(data?.shopping);
    return {pantry, shopping};
}

export async function updateKitchen(edit) {
    function save() {
        const state = readKitchen();
        if (!state) throw new Error("无法读取浏览器存储");
        edit(state);
        for (const id of state.pantry) state.shopping.delete(id);
        // 买到食材时只写一次，避免清单和冰箱只更新了一边。
        localStorage.setItem(storageKey, JSON.stringify({
            pantry: [...state.pantry],
            shopping: [...state.shopping]
        }));
        return state;
    }
    // 多个标签同时操作时，先取得锁再读取最新选择。
    return navigator.locks ? navigator.locks.request(storageKey, save) : save();
}

export function onKitchenChange(refresh) {
    window.addEventListener("storage", event => {
        if (event.key === storageKey || event.key === null) refresh();
    });
    window.addEventListener("pageshow", event => {
        if (event.persisted) refresh();
    });
}
