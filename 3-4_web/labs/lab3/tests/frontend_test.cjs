"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const handlers = {};
const elements = {};
const drawings = [];
let checkedY = [];
const navigations = [];

function node(tag = "div", id = "") {
    return {
        tag, id, value: "", dataset: {}, textContent: "", className: "", colSpan: 0,
        disabled: false, attributes: {}, children: [],
        setAttribute(name, value) { this.attributes[name] = value; },
        addEventListener(event, callback) { handlers[(id || tag) + ":" + event] = callback; },
        appendChild(child) { this.children.push(child); return child; },
        replaceChildren(...children) { this.children = children; },
        querySelector() { return null; },
        querySelectorAll() { return []; }
    };
}

function element(id) {
    return elements[id] ||= node("div", id);
}

const context = new Proxy({}, {
    get: (_, name) => (...args) => drawings.push([name, ...args]),
    set: () => true
});

const canvas = element("coordinateCanvas");
Object.assign(canvas, {
    width: 680,
    height: 500,
    dataset: {radius: "", controller: "/lab3/controller"},
    getContext: () => context,
    getBoundingClientRect: () => ({left: 10, top: 20, width: 340, height: 250})
});

const submitButton = element("submitButton");
const form = element("pointForm");
form.querySelector = selector => selector === 'button[type="submit"]' ? submitButton : null;
form.querySelectorAll = selector => selector === 'input[name="y"]:checked' ? checkedY : [];
element("resultsBody");

const radiusButtons = [1, 2, 3, 4, 5].map(value => {
    const button = element("radius" + value);
    button.dataset.radius = String(value);
    return button;
});

const document = {
    getElementById: element,
    createElement: tag => node(tag),
    querySelectorAll(selector) {
        if (selector === ".radius-button") return radiusButtons;
        if (selector === "#pointHistory [data-x]") return [];
        return [];
    }
};

const location = {
    origin: "http://localhost:8080",
    href: "http://localhost:8080/lab3/",
    assign(url) {
        this.href = url;
        navigations.push(new URL(url));
    }
};
const sandbox = {
    document,
    window: {location},
    URL,
    URLSearchParams,
    console,
    fetch: () => { throw new Error("Point checks must navigate, not fetch"); }
};

function flush() {
    return new Promise(resolve => setImmediate(resolve));
}

(async () => {
    const source = fs.readFileSync(path.join(__dirname, "../src/main/webapp/js/script.js"), "utf8");
    vm.runInNewContext(source, sandbox);

    handlers["coordinateCanvas:click"]({clientX: 200, clientY: 125});
    assert.equal(navigations.length, 0, "Click without R must not navigate");
    assert.match(element("graphMessage").textContent, /сначала выберите/);

    handlers["radius3:click"]();
    assert.equal(element("r").value, "3");
    assert.equal(radiusButtons[2].attributes["aria-pressed"], "true");

    handlers["coordinateCanvas:click"]({clientX: 200, clientY: 125});
    await flush();
    assert.equal(navigations.length, 1);
    assert.equal(navigations[0].pathname, "/lab3/controller");
    assert.equal(navigations[0].searchParams.get("source"), "graph");
    assert.equal(navigations[0].searchParams.get("x"), "1.000000");
    assert.equal(navigations[0].searchParams.get("y"), "1.000000");
    assert.equal(navigations[0].searchParams.get("r"), "3");
    assert.equal(location.href, navigations[0].href);

    function submit(x, selectedY) {
        element("x").value = x;
        checkedY = selectedY;
        let prevented = false;
        handlers["pointForm:submit"]({preventDefault: () => { prevented = true; }});
        return prevented;
    }

    const callsBeforeInvalid = navigations.length;
    assert.equal(submit("0", []), true);
    assert.equal(navigations.length, callsBeforeInvalid);
    for (const x of ["", "NaN", "Infinity", "1e0", "0x1", "3.01", "-5.01", "0.12345678901"]) {
        assert.equal(submit(x, [{value: "0"}]), true, x);
        assert.equal(navigations.length, callsBeforeInvalid, x);
    }

    assert.equal(submit("-0,5", [{value: "-1"}, {value: "1"}]), true);
    await flush();
    assert.equal(navigations.length, callsBeforeInvalid + 1);
    const formCall = navigations.at(-1);
    assert.equal(formCall.pathname, "/lab3/controller");
    assert.equal(formCall.searchParams.get("source"), "form");
    assert.equal(formCall.searchParams.get("x"), "-0.5");
    assert.deepEqual(formCall.searchParams.getAll("y"), ["-1", "1"]);
    assert.equal(location.href, formCall.href);

    assert.ok(drawings.some(([name, ...args]) => name === "arc" && args[3] === -Math.PI / 2 && args[4] === 0));
    assert.ok(drawings.some(([name, ...args]) => name === "fillRect" && args[0] === 340 && args[1] === 250));
    console.log("Frontend tests passed: form and Canvas GET navigation, validation, multiple Y, drawing.");
})().catch(error => {
    console.error(error);
    process.exitCode = 1;
});
