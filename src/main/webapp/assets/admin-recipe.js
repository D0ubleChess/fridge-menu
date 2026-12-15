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
