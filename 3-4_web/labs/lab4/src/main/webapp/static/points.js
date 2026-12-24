'use strict';

const form = document.querySelector('#pointForm');
const x = document.querySelector('#x');
const y = document.querySelector('#y');
const r = document.querySelector('#r');
const graph = document.querySelector('#graph');
const error = document.querySelector('#error');
const hint = document.querySelector('#hint');
const scale = 40;

function showRadius() {
    const radius = Number(r.value) || 4;
    document.querySelector('#area').setAttribute('transform', `scale(${radius})`);
    for (const mark of graph.querySelectorAll('[data-factor]')) {
        const offset = radius * scale * Number(mark.dataset.factor);
        mark.querySelector('.x-mark').setAttribute('transform', `translate(${offset} 0)`);
        mark.querySelector('.y-mark').setAttribute('transform', `translate(0 ${-offset})`);
    }
    graph.classList.toggle('small-radius', radius === 1);
    hint.classList.remove('error');
    hint.textContent = r.value ? `Выбран радиус R = ${radius}.`
        : 'Область показана схематично. Сначала выберите радиус R.';
}

function setupButtons(selector, field) {
    const buttons = document.querySelectorAll(selector + ' button');
    for (const button of buttons) {
        button.onclick = () => {
            field.value = button.value;
            for (const item of buttons) {
                item.setAttribute('aria-pressed', item === button);
            }
            error.textContent = '';
            if (field === r) showRadius();
        };
    }
}

setupButtons('#xs', x);
setupButtons('#rs', r);
showRadius();

form.onsubmit = event => {
    const text = y.value.trim().replace(',', '.');
    if (x.value === '' || !Number.isInteger(2 * Number(x.value)) || Math.abs(Number(x.value)) > 2) {
        error.textContent = 'Выберите X.';
    } else if (!/^[+-]?(?:\d{1,6}|\d{0,6}\.\d{1,10})$/.test(text) || Math.abs(Number(text)) >= 3) {
        error.textContent = 'Введите Y строго между −3 и 3, до 10 знаков после запятой.';
        y.focus();
    } else if (!/^[1-5]$/.test(r.value)) {
        error.textContent = 'Выберите радиус R.';
    } else {
        form.elements.source.value = 'form';
        return;
    }
    event.preventDefault();
};

graph.onclick = event => {
    if (!/^[1-5]$/.test(r.value)) {
        hint.classList.add('error');
        hint.textContent = 'Нельзя определить координаты: сначала выберите радиус R.';
        return;
    }
    const cursor = new DOMPoint(event.clientX, event.clientY);
    const position = cursor.matrixTransform(graph.getScreenCTM().inverse());
    x.value = (position.x / scale).toFixed(3);
    y.value = (-position.y / scale).toFixed(3);
    form.elements.source.value = 'graph';
    form.submit();
};