const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");
const msgBox = document.getElementById("msg");

function showError(text) {
    msgBox.className = "error";
    msgBox.textContent = text;
}
function showSuccess(text) {
    msgBox.className = "success";
    msgBox.textContent = text;
}

async function handleAuth(path, body) {
    try {
        const data = await apiFetch(path, {
            method: "POST",
            body: JSON.stringify(body)
        });
        setToken(data.token);
        localStorage.setItem("userId", data.userId);
        localStorage.setItem("username", data.username);
        showSuccess(`Успех! Добро пожаловать, ${data.username}. Перенаправление...`);
        setTimeout(() => window.location.href = "/events.html", 600);
    } catch (e) {
        showError(e.message);
    }
}

loginForm.addEventListener("submit", (e) => {
    e.preventDefault();
    handleAuth("/api/auth/login", {
        username: loginForm.username.value.trim(),
        password: loginForm.password.value
    });
});

registerForm.addEventListener("submit", (e) => {
    e.preventDefault();
    handleAuth("/api/auth/register", {
        username: registerForm.username.value.trim(),
        email: registerForm.email.value.trim(),
        password: registerForm.password.value
    });
});

// Если уже залогинен — сразу на ивенты
if (getToken()) {
    window.location.href = "/events.html";
}