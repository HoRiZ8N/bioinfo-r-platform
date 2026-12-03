import { disconnectEvents } from "../api";
import { h } from "../dom";
import { navigate } from "../router";
import { session } from "../session";

const NAV = [
  { path: "/", label: "Личный кабинет", icon: "◉" },
  { path: "/tasks", label: "Задачи", icon: "▤" },
  { path: "/history", label: "История запусков", icon: "↺" },
  { path: "/experiments", label: "Эксперименты", icon: "≋" },
  { path: "/datasets", label: "Наборы данных", icon: "▦" },
  { path: "/profile", label: "Профиль", icon: "☺" },
];

function isActive(itemPath: string, path: string): boolean {
  if (itemPath === "/") return path === "/";
  return path === itemPath || path.startsWith(itemPath + "/") || (itemPath === "/history" && path.startsWith("/jobs/"));
}

export function logo(): HTMLElement {
  return h(
    "a",
    { href: "#/", class: "logo" },
    h("span", { class: "logo-mark" }, "R"),
    h("span", {}, h("strong", {}, "BioR"), " Lab"),
  );
}

export function layout(content: HTMLElement, path: string): HTMLElement {
  const user = session.user;
  const logout = () => {
    disconnectEvents();
    session.clear();
    navigate("/login");
  };
  return h(
    "div",
    { class: "shell" },
    h(
      "aside",
      { class: "sidebar" },
      logo(),
      h(
        "nav",
        { class: "nav" },
        NAV.map((item) =>
          h(
            "a",
            { href: `#${item.path}`, class: `nav-item${isActive(item.path, path) ? " active" : ""}` },
            h("span", { class: "nav-icon" }, item.icon),
            item.label,
          ),
        ),
      ),
      h(
        "div",
        { class: "sidebar-footer" },
        h("div", { class: "user-name" }, user?.fullName ?? ""),
        h("div", { class: "user-email" }, user?.email ?? ""),
        h("button", { class: "btn btn-ghost btn-sm", onclick: logout }, "Выйти"),
      ),
    ),
    h("main", { class: "content" }, content),
  );
}
