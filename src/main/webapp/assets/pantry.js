const storageKey = "fridge-menu.pantry";

export function readPantry() {
    try {
        const ids = JSON.parse(localStorage.getItem(storageKey));
        return new Set(Array.isArray(ids) ? ids.filter(Number.isSafeInteger) : []);
    } catch {
        return new Set();
    }
}

export function savePantry(selected) {
    try {
        localStorage.setItem(storageKey, JSON.stringify([...selected]));
    } catch {
        // 浏览器禁止本地存储时仍可在当前页面选菜。
    }
}

export function onPantryChange(refresh) {
    window.addEventListener("storage", event => {
        if (event.key === storageKey || event.key === null) refresh();
    });
    window.addEventListener("pageshow", event => {
        if (event.persisted) refresh();
    });
}
