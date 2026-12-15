const portions = document.querySelector("#portions");
const add = document.querySelector("#add-portion");

function updateButtons() {
    for (const button of portions.querySelectorAll("[data-remove]")) {
        button.disabled = portions.childElementCount === 1;
    }
    add.disabled = portions.childElementCount >= portions.querySelector("select").options.length - 1;
}

add.addEventListener("click", () => {
    const row = portions.firstElementChild.cloneNode(true);
    row.querySelector("select").value = "";
    row.querySelector("input").value = "";
    portions.append(row);
    updateButtons();
    row.querySelector("select").focus();
});

portions.addEventListener("click", event => {
    if (!event.target.matches("[data-remove]")) return;
    const row = event.target.closest(".portion");
    const next = row.nextElementSibling || row.previousElementSibling;
    row.remove();
    updateButtons();
    next.querySelector("select").focus();
});

updateButtons();

const cover = document.querySelector('input[name="cover"]');
const preview = document.querySelector("#cover-preview");
const original = preview.src;
const cancel = document.querySelector("#cancel-cover");
const message = document.querySelector("#cover-status");
let previewUrl;

function resetPreview() {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    previewUrl = null;
    preview.src = original;
    preview.alt = "当前菜谱封面";
    message.textContent = "";
    cover.setCustomValidity("");
    cancel.hidden = true;
}

function invalidCover(reason) {
    resetPreview();
    message.textContent = reason;
    cover.setCustomValidity(reason);
    cancel.hidden = false;
}

cover.addEventListener("change", () => {
    resetPreview();
    const file = cover.files[0];
    if (!file) return;
    if (file.type && !["image/jpeg", "image/png"].includes(file.type)) {
        invalidCover("封面只支持 JPEG 或 PNG 图片。");
        return;
    }
    if (file.size > 5 * 1024 * 1024) {
        invalidCover("封面不能超过 5 MB，请压缩后重新选择。");
        return;
    }
    previewUrl = URL.createObjectURL(file);
    preview.src = previewUrl;
    preview.alt = "待保存的菜谱封面";
    message.textContent = file.name + "，保存菜谱后生效。";
    cancel.hidden = false;
});

preview.addEventListener("error", () => {
    if (previewUrl) invalidCover("无法预览，请选择完整的 JPEG 或 PNG 图片。");
});

cancel.addEventListener("click", () => {
    cover.value = "";
    resetPreview();
    cover.focus();
});
