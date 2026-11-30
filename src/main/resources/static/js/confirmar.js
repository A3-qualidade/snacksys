// Pede confirmação antes de enviar formulários que apagam dados.
document.querySelectorAll("form[data-confirmar]").forEach((form) => {
    form.addEventListener("submit", (evento) => {
        if (!globalThis.confirm(form.dataset.confirmar)) {
            evento.preventDefault();
        }
    });
});
