requireAuth();
document.getElementById("logout-link").addEventListener("click", (e) => {
    e.preventDefault(); logout();
});

const msg = document.getElementById("msg");
function showError(t) { msg.className = "error"; msg.textContent = t; msg.style.display = "block"; }
function clearMsg() { msg.style.display = "none"; }

const WEEKDAYS = ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"];
const MONTHS = [
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
];

// Текущий отображаемый месяц (первое число)
let viewYear, viewMonth;

// Кэш наград на текущий игровой день (ключ — ISO-дата в поясе пользователя)
let rewardsByDate = {};
let rewardsLoaded = false;

const userTimeZone = Intl.DateTimeFormat().resolvedOptions().timeZone;

function initView() {
    const now = new Date();
    viewYear = now.getFullYear();
    viewMonth = now.getMonth();
}

function startOfMonth(year, month) {
    return new Date(year, month, 1);
}
function endOfMonth(year, month) {
    return new Date(year, month + 1, 0, 23, 59, 59, 999);
}

// Понедельник как первый день недели: 0=Пн ... 6=Вс
function mondayIndex(date) {
    const d = date.getDay(); // 0=Вс
    return (d + 6) % 7;
}

// Локальная дата в формате YYYY-MM-DD (в поясе пользователя)
function localDateKey(date) {
    const fmt = new Intl.DateTimeFormat("en-CA", {
        timeZone: userTimeZone,
        year: "numeric", month: "2-digit", day: "2-digit"
    });
    return fmt.format(date); // en-CA даёт YYYY-MM-DD
}

async function loadRewards() {
    if (rewardsLoaded) return;
    try {
        const items = await apiFetch("/api/rewards/status");
        rewardsByDate = {};
        for (const r of items) {
            rewardsByDate[r.gameDate] = r; // canClaim, rewardKey, amount
        }
        rewardsLoaded = true;
    } catch (e) {
        // Награды не критичны для календаря — просто не показываем бейджи
        console.warn("Failed to load rewards:", e.message);
    }
}

async function loadEventsForRange(fromIso, toIso) {
    return await apiFetch(
        `/api/events?from=${encodeURIComponent(fromIso)}&to=${encodeURIComponent(toIso)}`
    );
}

function groupEventsByLocalDate(events) {
    const map = {};
    for (const e of events) {
        // Ивент может пересекать полночь — показываем его на дне начала
        const start = new Date(e.startTime);
        const key = localDateKey(start);
        (map[key] ||= []).push(e);
    }
    return map;
}

function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[c]));
}

function formatTime(iso) {
    return new Intl.DateTimeFormat("ru-RU", {
        timeZone: userTimeZone,
        hour: "2-digit", minute: "2-digit"
    }).format(new Date(iso));
}

function renderCalendar(eventsByDate) {
    const grid = document.getElementById("calendar-grid");
    grid.innerHTML = "";

    // Заголовки дней недели
    for (const w of WEEKDAYS) {
        const el = document.createElement("div");
        el.className = "weekday";
        el.textContent = w;
        grid.appendChild(el);
    }

    const first = startOfMonth(viewYear, viewMonth);
    const last = endOfMonth(viewYear, viewMonth);

    // Сколько пустых ячеек до первого числа
    const leading = mondayIndex(first);

    // Начало сетки — понедельник недели, содержащей 1-е число
    const gridStart = new Date(first);
    gridStart.setDate(first.getDate() - leading);

    // Сколько всего ячеек: доводим до конца недели, содержащей последнее число
    const trailing = 6 - mondayIndex(last);
    const totalCells = leading + last.getDate() + trailing;

    const todayKey = localDateKey(new Date());

    for (let i = 0; i < totalCells; i++) {
        const cellDate = new Date(gridStart);
        cellDate.setDate(gridStart.getDate() + i);

        const dayEl = document.createElement("div");
        dayEl.className = "calendar-day";

        const inMonth = cellDate.getMonth() === viewMonth;
        if (!inMonth) dayEl.classList.add("other-month");

        const key = localDateKey(cellDate);
        if (key === todayKey) dayEl.classList.add("today");

        // Номер дня
        const num = document.createElement("div");
        num.className = "day-number";
        num.textContent = cellDate.getDate();
        dayEl.appendChild(num);

        // Ивенты
        const dayEvents = eventsByDate[key] || [];
        for (const e of dayEvents.slice(0, 3)) {
            const chip = document.createElement("div");
            chip.className = "event-chip";
            chip.dataset.type = e.eventType;
            chip.title = `${e.title} (${formatTime(e.startTime)}–${formatTime(e.endTime)})`;
            chip.textContent = `${formatTime(e.startTime)} ${e.title}`;
            dayEl.appendChild(chip);
        }
        if (dayEvents.length > 3) {
            const more = document.createElement("div");
            more.className = "muted";
            more.style.fontSize = "0.7rem";
            more.textContent = `+${dayEvents.length - 3} ещё`;
            dayEl.appendChild(more);
        }

        // Награда (только на «сегодня» в игровом поясе)
        const reward = rewardsByDate[key];
        if (reward) {
            const chip = document.createElement("div");
            chip.className = "reward-chip" + (reward.canClaim ? "" : " claimed");
            chip.textContent = reward.canClaim
                ? `🎁 ${reward.rewardKey}`
                : `✓ ${reward.rewardKey}`;
            chip.title = reward.canClaim
                ? `Доступна награда: ${reward.rewardKey} ×${reward.amount}`
                : `Награда уже получена: ${reward.rewardKey}`;
            dayEl.appendChild(chip);
        }

        grid.appendChild(dayEl);
    }
}

async function reload() {
    clearMsg();
    document.getElementById("month-label").textContent =
        `${MONTHS[viewMonth]} ${viewYear}`;

    // Диапазон для запроса: с запасом в неделю до и после, чтобы захватить края сетки
    const gridFrom = new Date(viewYear, viewMonth, 1);
    gridFrom.setDate(gridFrom.getDate() - 7);
    const gridTo = new Date(viewYear, viewMonth + 1, 0);
    gridTo.setDate(gridTo.getDate() + 7);

    try {
        await loadRewards();
        const events = await loadEventsForRange(gridFrom.toISOString(), gridTo.toISOString());
        renderCalendar(groupEventsByLocalDate(events));
    } catch (e) {
        showError("Не удалось загрузить календарь: " + e.message);
        renderCalendar({}); // показываем пустую сетку
    }
}

document.getElementById("prev-btn").addEventListener("click", () => {
    viewMonth--;
    if (viewMonth < 0) { viewMonth = 11; viewYear--; }
    reload();
});
document.getElementById("next-btn").addEventListener("click", () => {
    viewMonth++;
    if (viewMonth > 11) { viewMonth = 0; viewYear++; }
    reload();
});

initView();
reload();