// Animações do totem. Com "reduzir movimento" ligado no sistema, tudo muda na hora.

const reduzido = globalThis.matchMedia("(prefers-reduced-motion: reduce)");
const CURVA = "cubic-bezier(0.2, 0.8, 0.2, 1)";

function animar(elemento, quadros, duracao) {
    return elemento.animate(quadros, { duration: reduzido.matches ? 0 : duracao, easing: CURVA });
}

// Durante o giro o elemento tem caracteres repetidos, por isso o valor fica guardado à parte
export const textoDe = (elemento) => elemento?.dataset.valor ?? elemento?.textContent;

// Só os caracteres que mudaram giram: para cima quando o valor aumenta, para baixo quando diminui
export function trocarNumero(elemento, novo, sentido) {
    const antigo = textoDe(elemento);
    if (antigo === novo) {
        return;
    }
    elemento.dataset.valor = novo;
    elemento.textContent = novo;
    if (reduzido.matches) {
        return;
    }
    const diferenca = novo.length - antigo.length;
    elemento.replaceChildren(...[...novo].map((caractere, i) => {
        const coluna = document.createElement("span");
        coluna.className = "digito";
        const atual = document.createElement("span");
        atual.textContent = caractere;
        coluna.append(atual);
        const anterior = antigo[i - diferenca] ?? "";
        if (anterior !== caractere) {
            const saindo = document.createElement("span");
            saindo.className = "digito-saindo";
            saindo.setAttribute("aria-hidden", "true");
            saindo.textContent = anterior;
            coluna.append(saindo);
            const passo = sentido < 0 ? -100 : 100;
            animar(atual, [{ transform: `translateY(${passo}%)`, opacity: 0 }, { transform: "none", opacity: 1 }], 280);
            animar(saindo, [{ transform: "none", opacity: 1 }, { transform: `translateY(${-passo}%)`, opacity: 0 }], 280)
                .finished.then(() => saindo.remove(), () => {});
        }
        return coluna;
    }));
}

// Recolhe o item removido antes de redesenhar a lista
export function recolher(elemento) {
    const altura = elemento.offsetHeight;
    elemento.classList.add("recolhendo");
    return animar(elemento, [
        { height: `${altura}px`, opacity: 1 },
        { height: "0px", opacity: 0, marginTop: "-12px", paddingTop: 0, paddingBottom: 0, transform: "translateX(-24px)" },
    ], 240).finished.catch(() => {});
}

export function chacoalhar(elemento) {
    animar(elemento, [0, -8, 7, -4, 0].map((x) => ({ transform: `translateX(${x}px)` })), 320);
}

export function pulsar(elemento) {
    animar(elemento, [{ transform: "scale(1)" }, { transform: "scale(1.25)" }, { transform: "scale(1)" }], 320);
}

export function esperarFim(elemento, duracao) {
    return new Promise((pronto) => {
        if (reduzido.matches || !elemento) {
            pronto();
            return;
        }
        setTimeout(pronto, duracao);
    });
}
