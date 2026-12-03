import { api, connectEvents } from "../api";
import { logo } from "../components/layout";
import { errorMessage } from "../components/toast";
import { h } from "../dom";
import { navigate } from "../router";
import { session } from "../session";
import type { TokenResponse } from "../types";

function authShell(title: string, form: HTMLFormElement, footer: HTMLElement): HTMLElement {
  return h(
    "div",
    { class: "auth" },
    h(
      "div",
      { class: "auth-aside" },
      logo(),
      h("h2", {}, "Биоинформатика на R — в браузере"),
      h(
        "ul",
        { class: "auth-points" },
        h("li", {}, "Анализ данных мониторинга specdata"),
        h("li", {}, "Сборка генома графами де Брюйна"),
        h("li", {}, "Выравнивание Нидлмана–Вунша и Смита–Уотермана"),
        h("li", {}, "Векторизация нуклеотидных последовательностей"),
      ),
      h("p", { class: "auth-note" }, "R-скрипты выполняются на сервере, результаты сохраняются в личном кабинете."),
    ),
    h("div", { class: "auth-main" }, h("div", { class: "auth-card" }, h("h1", {}, title), form, footer)),
  );
}

function submitHandler(form: HTMLFormElement, action: (data: FormData) => Promise<TokenResponse>): void {
  const error = h("div", { class: "alert alert-error", hidden: true });
  form.prepend(error);
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = form.querySelector("button[type=submit]") as HTMLButtonElement;
    button.disabled = true;
    error.hidden = true;
    try {
      const response = await action(new FormData(form));
      session.save(response.accessToken, response.user);
      connectEvents();
      navigate("/");
    } catch (e) {
      error.textContent = errorMessage(e);
      error.hidden = false;
    } finally {
      button.disabled = false;
    }
  });
}

export function loginPage(): HTMLElement {
  const form = h(
    "form",
    { class: "form" },
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Email"), h("input", { name: "email", type: "email", required: true, autocomplete: "email" })),
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Пароль"), h("input", { name: "password", type: "password", required: true, autocomplete: "current-password" })),
    h("button", { type: "submit", class: "btn btn-primary btn-block" }, "Войти"),
  );
  submitHandler(form, (d) => api.login({ email: String(d.get("email")), password: String(d.get("password")) }));
  return authShell("Вход", form, h("p", { class: "muted" }, "Нет аккаунта? ", h("a", { href: "#/register" }, "Зарегистрироваться")));
}

export function registerPage(): HTMLElement {
  const form = h(
    "form",
    { class: "form" },
    h("label", { class: "field" }, h("span", { class: "field-label" }, "ФИО"), h("input", { name: "fullName", required: true, autocomplete: "name" })),
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Email"), h("input", { name: "email", type: "email", required: true, autocomplete: "email" })),
    h(
      "label",
      { class: "field" },
      h("span", { class: "field-label" }, "Организация / группа"),
      h("input", { name: "organization", placeholder: "необязательно" }),
    ),
    h(
      "label",
      { class: "field" },
      h("span", { class: "field-label" }, "Пароль"),
      h("input", { name: "password", type: "password", required: true, minlength: 8, autocomplete: "new-password" }),
      h("span", { class: "field-hint" }, "Не менее 8 символов"),
    ),
    h("button", { type: "submit", class: "btn btn-primary btn-block" }, "Создать аккаунт"),
  );
  submitHandler(form, (d) =>
    api.register({
      fullName: String(d.get("fullName")),
      email: String(d.get("email")),
      organization: String(d.get("organization") ?? ""),
      password: String(d.get("password")),
    }),
  );
  return authShell("Регистрация", form, h("p", { class: "muted" }, "Уже есть аккаунт? ", h("a", { href: "#/login" }, "Войти")));
}
