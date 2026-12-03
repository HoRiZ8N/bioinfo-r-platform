import { api } from "../api";
import { errorMessage, toast } from "../components/toast";
import { card, pageHeader } from "../components/ui";
import { formatDate, h } from "../dom";
import { session } from "../session";

export async function profilePage(): Promise<HTMLElement> {
  const user = await api.me();
  session.updateUser(user);
  const fullName = h("input", { name: "fullName", required: true, value: user.fullName });
  const organization = h("input", { name: "organization", value: user.organization ?? "" });
  const profileForm = h(
    "form",
    {
      class: "form",
      onsubmit: async (e: Event) => {
        e.preventDefault();
        try {
          session.updateUser(await api.updateProfile({ fullName: fullName.value, organization: organization.value }));
          toast("Профиль сохранён");
        } catch (err) {
          toast(errorMessage(err), "error");
        }
      },
    },
    h("label", { class: "field" }, h("span", { class: "field-label" }, "ФИО"), fullName),
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Организация / группа"), organization),
    h("button", { type: "submit", class: "btn btn-primary" }, "Сохранить"),
  );
  const current = h("input", { type: "password", required: true, autocomplete: "current-password" });
  const next = h("input", { type: "password", required: true, minlength: 8, autocomplete: "new-password" });
  const passwordForm = h(
    "form",
    {
      class: "form",
      onsubmit: async (e: Event) => {
        e.preventDefault();
        try {
          await api.changePassword({ currentPassword: current.value, newPassword: next.value });
          current.value = "";
          next.value = "";
          toast("Пароль изменён");
        } catch (err) {
          toast(errorMessage(err), "error");
        }
      },
    },
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Текущий пароль"), current),
    h("label", { class: "field" }, h("span", { class: "field-label" }, "Новый пароль"), next),
    h("button", { type: "submit", class: "btn btn-ghost" }, "Изменить пароль"),
  );
  return h(
    "div",
    { class: "page" },
    pageHeader("Профиль", `${user.email} · зарегистрирован ${formatDate(user.createdAt)}`),
    h("div", { class: "grid-2" }, card("Личные данные", profileForm), card("Смена пароля", passwordForm)),
  );
}
