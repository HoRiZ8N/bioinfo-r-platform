import "./styles.css";
import { connectEvents } from "./api";
import { layout } from "./components/layout";
import { loginPage, registerPage } from "./pages/auth";
import { dashboardPage } from "./pages/dashboard";
import { datasetsPage } from "./pages/datasets";
import { experimentPage, experimentsPage } from "./pages/experiments";
import { historyPage } from "./pages/history";
import { jobPage } from "./pages/job";
import { profilePage } from "./pages/profile";
import { taskRunPage, tasksPage } from "./pages/tasks";
import { render, route, setShell } from "./router";

const app = document.getElementById("app")!;

route("/login", loginPage, { public: true, shell: false });
route("/register", registerPage, { public: true, shell: false });
route("/", dashboardPage);
route("/tasks", tasksPage);
route("/tasks/:id", taskRunPage);
route("/jobs/:id", jobPage);
route("/history", historyPage);
route("/experiments", experimentsPage);
route("/experiments/:id", experimentPage);
route("/datasets", datasetsPage);
route("/profile", profilePage);
setShell(layout);

connectEvents();
window.addEventListener("hashchange", () => render(app));
render(app);
