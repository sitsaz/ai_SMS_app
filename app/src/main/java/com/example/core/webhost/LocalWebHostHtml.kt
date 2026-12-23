package com.example.core.webhost

object LocalWebHostHtml {
    fun renderAppHtml(): String = HTML_CONTENT

    private val HTML_CONTENT = """
<!doctype html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>AI SMS Manager — Web</title>
<style>
:root{
  --bg:#f4f6fa;--surface:#ffffff;--surface2:#eef1f6;--surface3:#e4e9f2;
  --text:#161b26;--muted:#5b6475;--primary:#2563eb;--primary-fg:#ffffff;
  --primary-soft:#dbeafe;--danger:#dc2626;--danger-soft:#fee2e2;--border:#dce2ec;
  --ok:#059669;--ok-soft:#d1fae5;--radius:14px;
}
[data-theme="dark"]{
  --bg:#0e1218;--surface:#161c25;--surface2:#1e2633;--surface3:#283244;
  --text:#eef2f7;--muted:#9aa6ba;--primary:#60a5fa;--primary-fg:#081224;
  --primary-soft:#1d345c;--danger:#f87171;--danger-soft:#4a1d1d;--border:#2b3648;
  --ok:#34d399;--ok-soft:#143d2d;
}
*{box-sizing:border-box}
html,body{margin:0;height:100%;font-family:system-ui,-apple-system,"Vazirmatn","Segoe UI",Roboto,sans-serif;background:var(--bg);color:var(--text)}
button,input,select,textarea{font:inherit;color:inherit}
button{cursor:pointer;border:1px solid transparent;background:var(--surface2);padding:8px 12px;border-radius:10px;transition:filter .15s}
button:hover{filter:brightness(.96)}
button.primary{background:var(--primary);color:var(--primary-fg);font-weight:600}
button.danger{background:var(--danger-soft);color:var(--danger)}
button.ghost{background:transparent;border-color:var(--border)}
button.chip{border-radius:999px;padding:6px 12px;font-size:.85rem;border:1px solid var(--border)}
button.chip.active{background:var(--primary-soft);color:var(--primary);border-color:var(--primary)}
input,select,textarea{background:var(--surface);border:1px solid var(--border);border-radius:10px;padding:8px 10px;outline:none}
input:focus,select:focus,textarea:focus{border-color:var(--primary)}
.hidden{display:none !important}
.login-wrap{min-height:100vh;display:flex;align-items:center;justify-content:center;padding:20px}
.login-card{width:100%;max-width:380px;background:var(--surface);border:1px solid var(--border);border-radius:20px;padding:28px;box-shadow:0 12px 36px rgba(0,0,0,.08);text-align:center}
.login-card h1{margin:0 0 8px;font-size:1.35rem}
.login-card p{margin:0 0 18px;color:var(--muted);font-size:.92rem}
.login-card input{width:100%;text-align:center;font-size:1.25rem;letter-spacing:4px;margin-bottom:12px}
.err{color:var(--danger);font-size:.86rem;min-height:20px;margin-top:8px}
.app{display:flex;flex-direction:column;height:100vh}
.topbar{display:flex;align-items:center;gap:10px;padding:10px 14px;background:var(--surface);border-bottom:1px solid var(--border);flex-wrap:wrap}
.brand{font-weight:700;font-size:1.05rem;margin-inline-end:8px}
.nav{display:flex;gap:6px;flex-wrap:wrap;flex:1}
.nav button{background:transparent;font-size:.9rem;padding:7px 11px;border-radius:10px}
.nav button.active{background:var(--primary-soft);color:var(--primary);font-weight:600}
.telemetry-pill{font-size:.78rem;background:var(--surface2);padding:5px 10px;border-radius:999px;color:var(--muted);display:flex;gap:8px;align-items:center}
.main{flex:1;overflow:hidden;position:relative;display:flex}
.panel{flex:1;display:flex;flex-direction:column;overflow:hidden;min-width:0}
.scroll-wrap{flex:1;position:relative;overflow:hidden;display:flex;flex-direction:column}
.scroll-area{flex:1;overflow-y:auto;padding:14px;display:flex;flex-direction:column;gap:10px}
.scroll-down-btn{position:absolute;bottom:14px;left:50%;transform:translateX(-50%);width:36px;height:36px;border-radius:50%;background:var(--primary-soft);color:var(--primary);border:1px solid var(--primary);box-shadow:0 4px 12px rgba(0,0,0,.15);display:flex;align-items:center;justify-content:center;font-size:1.1rem;padding:0;opacity:0;pointer-events:none;transition:opacity .2s}
.scroll-down-btn.show{opacity:1;pointer-events:auto}
.split{display:flex;flex:1;overflow:hidden;width:100%}
.split-list{width:340px;max-width:42%;border-inline-end:1px solid var(--border);display:flex;flex-direction:column;overflow:hidden;background:var(--surface)}
.split-detail{flex:1;display:flex;flex-direction:column;overflow:hidden;min-width:0}
@media(max-width:780px){
  .split-list{width:100%;max-width:100%}
  .split.in-thread .split-list{display:none}
  .split:not(.in-thread) .split-detail{display:none}
}
.toolbar{display:flex;gap:8px;padding:10px 14px;background:var(--surface);border-bottom:1px solid var(--border);align-items:center;flex-wrap:wrap}
.toolbar input,.toolbar select{font-size:.88rem}
.card{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);padding:12px 14px;cursor:pointer;display:flex;flex-direction:column;gap:4px}
.card:hover{border-color:var(--primary)}
.card.selected{background:var(--primary-soft);border-color:var(--primary)}
.card-row{display:flex;align-items:center;justify-content:space-between;gap:8px}
.title{font-weight:600;font-size:.95rem;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.meta{font-size:.76rem;color:var(--muted)}
.snippet{font-size:.87rem;color:var(--muted);display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;word-break:break-word}
.badge{background:var(--primary);color:var(--primary-fg);font-size:.72rem;border-radius:999px;padding:2px 8px;font-weight:600}
.badge.ok{background:var(--ok-soft);color:var(--ok)}
.badge.warn{background:var(--danger-soft);color:var(--danger)}
.bubble{max-width:78%;padding:10px 13px;border-radius:16px;background:var(--surface);border:1px solid var(--border);display:flex;flex-direction:column;gap:6px;word-break:break-word;white-space:pre-wrap}
.bubble.out{align-self:flex-start;background:var(--primary-soft);border-color:transparent}
.bubble.in{align-self:flex-end}
html[dir="ltr"] .bubble.out{align-self:flex-end}
html[dir="ltr"] .bubble.in{align-self:flex-start}
.bubble-actions{display:flex;gap:4px;align-items:center;justify-content:space-between;font-size:.73rem;color:var(--muted)}
.bubble-actions button{padding:3px 7px;font-size:.75rem;background:transparent}
.bubble a{color:var(--primary);text-decoration:underline}
.composer{display:flex;gap:8px;padding:10px 12px;background:var(--surface);border-top:1px solid var(--border);align-items:flex-end}
.composer textarea{flex:1;min-height:42px;max-height:120px;resize:vertical}
.qr-bar{display:flex;gap:6px;padding:6px 12px;overflow-x:auto;background:var(--surface2);border-top:1px solid var(--border)}
.filters-box{display:flex;gap:8px;padding:10px 14px;background:var(--surface2);border-bottom:1px solid var(--border);flex-wrap:wrap;align-items:center}
.empty{margin:auto;text-align:center;color:var(--muted);padding:32px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:12px}
.setting-card{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);padding:14px;display:flex;flex-direction:column;gap:10px}
.setting-row{display:flex;align-items:center;justify-content:space-between;gap:10px}
.toast{position:fixed;bottom:18px;inset-inline-start:18px;background:var(--text);color:var(--bg);padding:9px 14px;border-radius:10px;font-size:.86rem;z-index:50;box-shadow:0 8px 24px rgba(0,0,0,.2)}
.modal-bg{position:fixed;inset:0;background:rgba(0,0,0,.45);display:flex;align-items:center;justify-content:center;padding:16px;z-index:40}
.modal{width:100%;max-width:440px;background:var(--surface);border-radius:18px;padding:20px;border:1px solid var(--border);display:flex;flex-direction:column;gap:10px}
.modal h3{margin:0}
</style>
</head>
<body>
<div id="loginView" class="login-wrap">
  <div class="login-card">
    <h1>AI SMS Manager</h1>
    <p id="loginSubtitle">برای دسترسی به نسخه تحت وب، رمز (PIN) نمایش‌داده‌شده در تنظیمات گوشی را وارد کنید.</p>
    <input id="pinInput" type="password" inputmode="text" placeholder="••••••" autocomplete="off"/>
    <button id="loginBtn" class="primary" style="width:100%">ورود / Sign In</button>
    <div id="loginErr" class="err"></div>
  </div>
</div>

<div id="appView" class="app hidden">
  <header class="topbar">
    <div class="brand">AI SMS Web</div>
    <nav class="nav" id="navBar">
      <button data-tab="messages" class="active"></button>
      <button data-tab="search"></button>
      <button data-tab="notifications"></button>
      <button data-tab="ai"></button>
      <button data-tab="schedule"></button>
      <button data-tab="settings"></button>
    </nav>
    <div class="telemetry-pill" id="telemetryPill"></div>
    <button id="themeToggleBtn" class="ghost" title="Theme">◐</button>
    <button id="logoutBtn" class="ghost"></button>
  </header>

  <main class="main">
    <!-- Messages -->
    <section id="tab-messages" class="split">
      <div class="split-list">
        <div class="toolbar">
          <select id="smsSortSelect" style="flex:1;min-width:130px"></select>
          <button id="markAllSmsBtn" class="ghost"></button>
          <button id="newSmsBtn" class="primary"></button>
        </div>
        <div class="scroll-wrap">
          <div id="convList" class="scroll-area"></div>
          <button class="scroll-down-btn" data-scroll="convList" title="Scroll down">↓</button>
        </div>
      </div>
      <div class="split-detail">
        <div class="toolbar" id="threadHeader">
          <button id="threadBackBtn" class="ghost">←</button>
          <div style="flex:1;min-width:0">
            <div id="threadTitle" class="title">—</div>
            <div id="threadSub" class="meta"></div>
          </div>
          <button id="threadWatchBtn" class="chip"></button>
          <button id="threadPinBtn" class="ghost"></button>
          <button id="threadExportBtn" class="ghost"></button>
          <button id="threadDeleteBtn" class="danger"></button>
        </div>
        <div class="scroll-wrap">
          <div id="msgList" class="scroll-area"></div>
          <button class="scroll-down-btn" data-scroll="msgList" title="Scroll down">↓</button>
        </div>
        <div id="quickReplyBar" class="qr-bar hidden"></div>
        <div class="composer">
          <button id="qrToggleBtn" class="ghost" title="Quick replies">⚡</button>
          <button id="openScheduleBtn" class="ghost" title="Schedule">⏱</button>
          <textarea id="smsDraft" rows="1"></textarea>
          <button id="sendSmsBtn" class="primary"></button>
        </div>
      </div>
    </section>

    <!-- Search -->
    <section id="tab-search" class="panel hidden">
      <div class="toolbar">
        <input id="searchInput" style="flex:1;min-width:180px"/>
        <button id="searchFiltersToggle" class="chip"></button>
        <button id="searchGoBtn" class="primary"></button>
      </div>
      <div id="searchFiltersBox" class="filters-box hidden">
        <select id="searchSource">
          <option value="ALL">All / همه</option>
          <option value="SMS_ONLY">SMS / پیامک</option>
          <option value="NOTIFICATIONS_ONLY">Alerts / اعلان</option>
        </select>
        <select id="searchDir">
          <option value="ALL">All / همه</option>
          <option value="INCOMING">Incoming / دریافتی</option>
          <option value="OUTGOING">Outgoing / ارسالی</option>
        </select>
        <select id="searchSort">
          <option value="NEWEST_FIRST">Newest / جدیدتر</option>
          <option value="OLDEST_FIRST">Oldest / قدیمی‌تر</option>
          <option value="SENDER_ASC">Sender / فرستنده</option>
        </select>
      </div>
      <div class="scroll-wrap">
        <div id="searchResults" class="scroll-area"></div>
        <button class="scroll-down-btn" data-scroll="searchResults" title="Scroll down">↓</button>
      </div>
    </section>

    <!-- Notifications -->
    <section id="tab-notifications" class="panel hidden">
      <div class="toolbar">
        <button id="notifFiltersToggle" class="chip"></button>
        <button id="notifReadAllBtn" class="ghost"></button>
        <button id="notifClearAllBtn" class="danger"></button>
        <button id="notifRefreshBtn" class="ghost">↻</button>
      </div>
      <div id="notifFiltersBox" class="filters-box hidden">
        <input id="notifQuery" style="min-width:180px" placeholder="Filter..."/>
        <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" id="notifUnreadOnly"/> Unread / خوانده‌نشده</label>
        <select id="notifCategory">
          <option value="ALL">All</option>
          <option value="FINANCE">Finance</option>
          <option value="MESSAGING">Messaging</option>
          <option value="SOCIAL">Social</option>
          <option value="SHOPPING">Shopping</option>
          <option value="SYSTEM">System</option>
          <option value="OTHER">Other</option>
        </select>
      </div>
      <div class="scroll-wrap">
        <div id="notifList" class="scroll-area"></div>
        <button class="scroll-down-btn" data-scroll="notifList" title="Scroll down">↓</button>
      </div>
    </section>

    <!-- AI Chat -->
    <section id="tab-ai" class="split">
      <div class="split-list">
        <div class="toolbar">
          <button id="aiNewTopicBtn" class="primary" style="flex:1"></button>
        </div>
        <div class="scroll-wrap">
          <div id="aiTopicsList" class="scroll-area"></div>
        </div>
      </div>
      <div class="split-detail">
        <div class="scroll-wrap">
          <div id="aiMsgList" class="scroll-area"></div>
          <button class="scroll-down-btn" data-scroll="aiMsgList" title="Scroll down">↓</button>
        </div>
        <div class="composer">
          <textarea id="aiDraft" rows="1"></textarea>
          <button id="aiStopBtn" class="danger hidden"></button>
          <button id="aiSendBtn" class="primary"></button>
        </div>
      </div>
    </section>

    <!-- Scheduled & Reply Watch -->
    <section id="tab-schedule" class="panel hidden">
      <div class="scroll-wrap">
        <div id="scheduleArea" class="scroll-area"></div>
        <button class="scroll-down-btn" data-scroll="scheduleArea" title="Scroll down">↓</button>
      </div>
    </section>

    <!-- Settings -->
    <section id="tab-settings" class="panel hidden">
      <div class="scroll-wrap">
        <div id="settingsArea" class="scroll-area"></div>
        <button class="scroll-down-btn" data-scroll="settingsArea" title="Scroll down">↓</button>
      </div>
    </section>
  </main>
</div>

<div id="modalRoot"></div>
<div id="toast" class="toast hidden"></div>

<script>
(() => {
  // Security: session token lives strictly in JS memory, never in localStorage/sessionStorage.
  let authToken = "";
  let isFa = true;
  let activeTab = "messages";
  let currentThread = null;
  let conversations = [];
  let contactsCache = [];
  let quickReplies = [];
  let activeTopicId = 0;
  let theme = "light";

  const T = {
    fa: {
      messages:"پیامک‌ها", search:"جستجو", notifications:"اعلان‌ها", ai:"هوش مصنوعی",
      schedule:"زمان‌بندی و انتظار", settings:"تنظیمات", logout:"خروج",
      sortUnread:"خوانده‌نشده‌ها اول", sortNewest:"جدید به قدیم", sortOldest:"قدیم به جدید", sortName:"نام (الف تا ی)",
      markAllRead:"خواندن همه", newSms:"پیام جدید", send:"ارسال", writeMsg:"متن پیامک...",
      filters:"فیلترها", go:"جستجو", clearAll:"پاک کردن همه",
      watch:"انتظار پاسخ", watching:"در حال انتظار", pin:"سنجاق", unpin:"حذف سنجاق",
      del:"حذف", exp:"خروجی", fwd:"فوروارد", copy:"کپی",
      aiNew:"چت جدید", aiHint:"سوال درباره پیامک‌ها یا اعلان‌ها...", stop:"توقف",
      noData:"موردی یافت نشد", copied:"کپی شد", sent:"انجام شد",
      confirmDel:"حذف شود؟", cancel:"انصراف", ok:"تایید", save:"ذخیره",
      sendNow:"ارسال الان", recipient:"شماره مقصد", body:"متن پیام", when:"زمان ارسال"
    },
    en: {
      messages:"Messages", search:"Search", notifications:"Alerts", ai:"AI Chat",
      schedule:"Scheduled", settings:"Settings", logout:"Sign out",
      sortUnread:"Unread first", sortNewest:"Newest first", sortOldest:"Oldest first", sortName:"Name (A–Z)",
      markAllRead:"Mark all read", newSms:"New SMS", send:"Send", writeMsg:"Type a message...",
      filters:"Filters", go:"Search", clearAll:"Clear all",
      watch:"Wait for reply", watching:"Watching", pin:"Pin", unpin:"Unpin",
      del:"Delete", exp:"Export", fwd:"Forward", copy:"Copy",
      aiNew:"New Chat", aiHint:"Ask about your SMS or alerts...", stop:"Stop",
      noData:"Nothing found", copied:"Copied", sent:"Done",
      confirmDel:"Delete this item?", cancel:"Cancel", ok:"Confirm", save:"Save",
      sendNow:"Send now", recipient:"Recipient number", body:"Message body", when:"Schedule time"
    }
  };
  const t = (k) => (isFa ? T.fa[k] : T.en[k]) || k;

  const $ = (id) => document.getElementById(id);
  const el = (tag, cls, text) => {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text !== undefined && text !== null) n.textContent = String(text);
    return n;
  };
  const safeUrl = (raw) => {
    try {
      const u = new URL(raw.startsWith("http") ? raw : "https://" + raw);
      return (u.protocol === "http:" || u.protocol === "https:") ? u.href : null;
    } catch { return null; }
  };
  const fmtTime = (ms) => {
    if (!ms) return "";
    try { return new Date(ms).toLocaleString(isFa ? "fa-IR" : "en-US", { dateStyle:"short", timeStyle:"short" }); }
    catch { return new Date(ms).toLocaleString(); }
  };
  const toast = (msg) => {
    const n = $("toast"); n.textContent = msg; n.classList.remove("hidden");
    clearTimeout(toast._t); toast._t = setTimeout(() => n.classList.add("hidden"), 2400);
  };

  async function api(path, opts = {}) {
    const headers = Object.assign({ "Content-Type": "application/json" }, opts.headers || {});
    if (authToken) headers["Authorization"] = "Bearer " + authToken;
    const res = await fetch(path, Object.assign({}, opts, { headers }));
    if (res.status === 401 && path !== "/api/auth/login") {
      authToken = ""; showLogin(); throw new Error("Session expired");
    }
    const text = await res.text();
    let data = {};
    try { data = text ? JSON.parse(text) : {}; } catch { data = { text }; }
    if (!res.ok) throw new Error(data.error || ("HTTP " + res.status));
    return data;
  }

  function applyLangAndLabels() {
    document.documentElement.lang = isFa ? "fa" : "en";
    document.documentElement.dir = isFa ? "rtl" : "ltr";
    document.querySelectorAll("#navBar button").forEach((b) => { b.textContent = t(b.dataset.tab); });
    $("logoutBtn").textContent = t("logout");
    $("markAllSmsBtn").textContent = t("markAllRead");
    $("newSmsBtn").textContent = "+ " + t("newSms");
    $("sendSmsBtn").textContent = t("send");
    $("smsDraft").placeholder = t("writeMsg");
    $("searchInput").placeholder = t("search") + "...";
    $("searchFiltersToggle").textContent = "⚙ " + t("filters");
    $("searchGoBtn").textContent = t("go");
    $("notifFiltersToggle").textContent = "⚙ " + t("filters");
    $("notifReadAllBtn").textContent = t("markAllRead");
    $("notifClearAllBtn").textContent = t("clearAll");
    $("threadPinBtn").textContent = t("pin");
    $("threadExportBtn").textContent = t("exp");
    $("threadDeleteBtn").textContent = t("del");
    $("aiNewTopicBtn").textContent = "+ " + t("aiNew");
    $("aiDraft").placeholder = t("aiHint");
    $("aiSendBtn").textContent = t("send");
    $("aiStopBtn").textContent = t("stop");
    const sel = $("smsSortSelect");
    const curVal = sel.value || "UNREAD_FIRST";
    sel.innerHTML = "";
    [["UNREAD_FIRST",t("sortUnread")],["NEWEST_FIRST",t("sortNewest")],["OLDEST_FIRST",t("sortOldest")],["NAME_ASC",t("sortName")]].forEach(([v,lbl]) => {
      const o = el("option", null, lbl); o.value = v; sel.appendChild(o);
    });
    sel.value = curVal;
  }

  function appendLinkifiedText(parent, rawText) {
    const text = String(rawText || "");
    const re = /(https?:\/\/[^\s<>()]+|www\.[^\s<>()]+)/gi;
    let last = 0, m;
    while ((m = re.exec(text)) !== null) {
      if (m.index > last) parent.appendChild(document.createTextNode(text.slice(last, m.index)));
      const href = safeUrl(m[0]);
      if (href) {
        const a = el("a", null, m[0]); a.href = href; a.target = "_blank"; a.rel = "noopener noreferrer";
        parent.appendChild(a);
      } else {
        parent.appendChild(document.createTextNode(m[0]));
      }
      last = m.index + m[0].length;
    }
    if (last < text.length) parent.appendChild(document.createTextNode(text.slice(last)));
  }

  function bindScrollToBottomButtons() {
    document.querySelectorAll(".scroll-down-btn").forEach((btn) => {
      const area = $(btn.dataset.scroll);
      if (!area) return;
      let timer;
      const check = () => {
        const dist = area.scrollHeight - area.scrollTop - area.clientHeight;
        if (dist > 80) {
          btn.classList.add("show");
          clearTimeout(timer);
          timer = setTimeout(() => btn.classList.remove("show"), 1800);
        } else {
          btn.classList.remove("show");
        }
      };
      area.addEventListener("scroll", check, { passive: true });
      btn.addEventListener("click", () => {
        area.scrollTo({ top: area.scrollHeight, behavior: "smooth" });
        btn.classList.remove("show");
      });
    });
  }

  function showLogin() {
    $("appView").classList.add("hidden");
    $("loginView").classList.remove("hidden");
    $("pinInput").focus();
  }
  function showApp() {
    $("loginView").classList.add("hidden");
    $("appView").classList.remove("hidden");
    applyLangAndLabels();
    refreshAll();
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll("#navBar button").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
    ["messages","search","notifications","ai","schedule","settings"].forEach((id) => {
      $("tab-" + id).classList.toggle("hidden", id !== tab);
    });
    if (tab === "messages") loadConversations();
    if (tab === "notifications") loadNotifications();
    if (tab === "ai") loadAiTopics();
    if (tab === "schedule") loadScheduleAndWatches();
    if (tab === "settings") loadSettings();
  }

  async function refreshAll() {
    await Promise.allSettled([loadStatus(), loadConversations(), loadQuickReplies()]);
  }

  async function loadStatus() {
    try {
      const d = await api("/api/status");
      const tel = d.telemetry || {};
      const ram = Math.round(tel.ramUsedPercent || 0);
      const cpu = Math.round(tel.cpuUsagePercent || 0);
      const tmp = (tel.temperatureCelsius || 0).toFixed(1);
      const p = $("telemetryPill");
      p.textContent = "RAM " + ram + "% • CPU " + cpu + "% • " + tmp + "°C";
    } catch {}
  }

  async function loadQuickReplies() {
    try {
      const d = await api("/api/settings");
      quickReplies = Array.isArray(d.quickReplies) ? d.quickReplies : [];
      const bar = $("quickReplyBar"); bar.innerHTML = "";
      quickReplies.forEach((qr) => {
        const b = el("button", "chip", qr);
        b.onclick = () => { $("smsDraft").value = qr; $("smsDraft").focus(); };
        bar.appendChild(b);
      });
    } catch {}
  }

  async function loadConversations() {
    const sort = $("smsSortSelect").value || "UNREAD_FIRST";
    const data = await api("/api/conversations?sort=" + encodeURIComponent(sort));
    conversations = data.conversations || [];
    const list = $("convList"); list.innerHTML = "";
    if (!conversations.length) { list.appendChild(el("div", "empty", t("noData"))); return; }
    conversations.forEach((c) => {
      const card = el("div", "card" + (currentThread && currentThread.threadId === c.threadId ? " selected" : ""));
      const top = el("div", "card-row");
      const name = (c.isPinned ? "📌 " : "") + (c.isReplyWatchActive ? "🔔 " : "") + c.displayName;
      top.appendChild(el("div", "title", name));
      top.appendChild(el("div", "meta", fmtTime(c.timestamp)));
      card.appendChild(top);
      const bot = el("div", "card-row");
      bot.appendChild(el("div", "snippet", c.body || ""));
      if (c.unreadCount > 0) bot.appendChild(el("span", "badge", c.unreadCount));
      card.appendChild(bot);
      card.onclick = () => openThread(c.threadId);
      list.appendChild(card);
    });
  }

  async function openThread(threadId) {
    const data = await api("/api/threads/" + threadId + "/messages");
    currentThread = data;
    $("tab-messages").classList.add("in-thread");
    $("threadTitle").textContent = data.displayName || data.address || ("#" + threadId);
    $("threadSub").textContent = data.address || "";
    const wb = $("threadWatchBtn");
    wb.textContent = data.isReplyWatchActive ? t("watching") : t("watch");
    wb.classList.toggle("active", !!data.isReplyWatchActive);
    const list = $("msgList"); list.innerHTML = "";
    const msgs = data.messages || [];
    if (!msgs.length) list.appendChild(el("div", "empty", t("noData")));
    msgs.forEach((m) => {
      const b = el("div", "bubble " + (m.isOutgoing ? "out" : "in"));
      const txt = el("div");
      appendLinkifiedText(txt, m.body);
      b.appendChild(txt);
      const foot = el("div", "bubble-actions");
      foot.appendChild(el("span", null, (m.isPinned ? "📌 " : "") + fmtTime(m.timestamp)));
      const acts = el("span");
      const cp = el("button", null, t("copy"));
      cp.onclick = () => navigator.clipboard?.writeText(m.body).then(() => toast(t("copied")));
      const fw = el("button", null, t("fwd"));
      fw.onclick = () => openForwardModal(m.body);
      const pn = el("button", null, m.isPinned ? t("unpin") : t("pin"));
      pn.onclick = async () => { await api("/api/messages/" + m.id + "/pin", { method:"POST", body:JSON.stringify({ pinned: !m.isPinned }) }); openThread(threadId); };
      const dl = el("button", null, t("del"));
      dl.onclick = async () => { if (!confirm(t("confirmDel"))) return; await api("/api/messages/" + m.id, { method:"DELETE" }); openThread(threadId); };
      [cp,fw,pn,dl].forEach((x) => acts.appendChild(x));
      foot.appendChild(acts);
      b.appendChild(foot);
      list.appendChild(b);
    });
    list.scrollTop = list.scrollHeight;
    await api("/api/threads/" + threadId + "/read", { method:"POST" }).catch(()=>{});
    loadConversations();
  }

  function showModal(title, builder) {
    const root = $("modalRoot"); root.innerHTML = "";
    const bg = el("div", "modal-bg");
    const box = el("div", "modal");
    box.appendChild(el("h3", null, title));
    builder(box, () => { root.innerHTML = ""; });
    bg.appendChild(box);
    bg.onclick = (e) => { if (e.target === bg) root.innerHTML = ""; };
    root.appendChild(bg);
  }

  async function ensureContacts() {
    if (contactsCache.length) return contactsCache;
    try { const d = await api("/api/contacts"); contactsCache = d.contacts || []; } catch {}
    return contactsCache;
  }

  function openNewSmsModal(prefillBody = "") {
    showModal(prefillBody ? t("fwd") : t("newSms"), async (box, close) => {
      const addr = el("input"); addr.placeholder = t("recipient");
      const body = el("textarea"); body.rows = 3; body.placeholder = t("body"); body.value = prefillBody;
      const list = el("div"); list.style.maxHeight = "150px"; list.style.overflowY = "auto"; list.style.display = "flex"; list.style.flexDirection = "column"; list.style.gap = "4px";
      const row = el("div", "card-row");
      const cancel = el("button", "ghost", t("cancel")); cancel.onclick = close;
      const ok = el("button", "primary", t("send"));
      ok.onclick = async () => {
        if (!addr.value.trim() || !body.value.trim()) return;
        const r = await api("/api/sms/send", { method:"POST", body:JSON.stringify({ address: addr.value.trim(), body: body.value.trim() }) });
        toast(t("sent")); close();
        if (r.threadId) openThread(r.threadId);
      };
      row.appendChild(cancel); row.appendChild(ok);
      box.appendChild(addr); box.appendChild(body); box.appendChild(list); box.appendChild(row);
      const contacts = await ensureContacts();
      contacts.slice(0, 40).forEach((c) => {
        const b = el("button", "ghost", c.displayName + " (" + c.phoneNumber + ")");
        b.style.textAlign = "start";
        b.onclick = () => { addr.value = c.phoneNumber; };
        list.appendChild(b);
      });
    });
  }
  const openForwardModal = (body) => openNewSmsModal(body);

  function openScheduleModal(defaultAddr = "", defaultThreadId = 0) {
    showModal(t("schedule"), (box, close) => {
      const addr = el("input"); addr.placeholder = t("recipient"); addr.value = defaultAddr;
      const body = el("textarea"); body.rows = 3; body.placeholder = t("body");
      const dt = el("input"); dt.type = "datetime-local";
      const soon = new Date(Date.now() + 3600000);
      dt.value = new Date(soon.getTime() - soon.getTimezoneOffset()*60000).toISOString().slice(0,16);
      const row = el("div", "card-row");
      const cancel = el("button", "ghost", t("cancel")); cancel.onclick = close;
      const ok = el("button", "primary", t("ok"));
      ok.onclick = async () => {
        const ts = new Date(dt.value).getTime();
        if (!addr.value.trim() || !body.value.trim() || !ts) return;
        await api("/api/scheduled", { method:"POST", body:JSON.stringify({ threadId: defaultThreadId, address: addr.value.trim(), body: body.value.trim(), scheduledAtMs: ts }) });
        toast(t("sent")); close();
        if (activeTab === "schedule") loadScheduleAndWatches();
      };
      row.appendChild(cancel); row.appendChild(ok);
      box.appendChild(addr); box.appendChild(body); box.appendChild(dt); box.appendChild(row);
    });
  }

  async function runSearch() {
    const q = $("searchInput").value.trim();
    const params = new URLSearchParams({
      q, source: $("searchSource").value, direction: $("searchDir").value, sort: $("searchSort").value
    });
    const d = await api("/api/search?" + params.toString());
    const box = $("searchResults"); box.innerHTML = "";
    const hits = d.results || [];
    if (!hits.length) { box.appendChild(el("div", "empty", t("noData"))); return; }
    hits.forEach((r) => {
      const c = el("div", "card");
      const top = el("div", "card-row");
      top.appendChild(el("div", "title", "[" + r.source + "] " + r.senderDisplayName));
      top.appendChild(el("div", "meta", fmtTime(r.timestamp)));
      c.appendChild(top);
      const sn = el("div", "snippet"); appendLinkifiedText(sn, r.body); c.appendChild(sn);
      if (r.source === "SMS" && r.threadId > 0) {
        c.onclick = () => { switchTab("messages"); openThread(r.threadId); };
      }
      box.appendChild(c);
    });
  }

  async function loadNotifications() {
    const p = new URLSearchParams({
      q: $("notifQuery").value.trim(),
      unreadOnly: String($("notifUnreadOnly").checked),
      category: $("notifCategory").value
    });
    const d = await api("/api/notifications?" + p.toString());
    const box = $("notifList"); box.innerHTML = "";
    const list = d.notifications || [];
    if (!list.length) { box.appendChild(el("div", "empty", t("noData"))); return; }
    list.forEach((n) => {
      const c = el("div", "card");
      const top = el("div", "card-row");
      top.appendChild(el("div", "title", (n.appName || "") + " • " + (n.senderOrTitle || "")));
      const right = el("span"); right.style.display = "flex"; right.style.gap = "6px"; right.style.alignItems = "center";
      if (!n.isRead) right.appendChild(el("span", "badge", "●"));
      right.appendChild(el("span", "meta", fmtTime(n.timestamp)));
      top.appendChild(right);
      c.appendChild(top);
      const b = el("div"); appendLinkifiedText(b, n.body); c.appendChild(b);
      const acts = el("div", "bubble-actions");
      acts.appendChild(el("span", "meta", n.category));
      const btns = el("span");
      if (!n.isRead) {
        const mr = el("button", null, "✓");
        mr.onclick = async () => { await api("/api/notifications/" + n.id + "/read", { method:"POST" }); loadNotifications(); };
        btns.appendChild(mr);
      }
      const dl = el("button", null, t("del"));
      dl.onclick = async () => { await api("/api/notifications/" + n.id, { method:"DELETE" }); loadNotifications(); };
      btns.appendChild(dl);
      acts.appendChild(btns);
      c.appendChild(acts);
      box.appendChild(c);
    });
  }

  async function loadAiTopics() {
    const d = await api("/api/ai/topics");
    const list = $("aiTopicsList"); list.innerHTML = "";
    (d.topics || []).forEach((tp) => {
      const c = el("div", "card" + (activeTopicId === tp.id ? " selected" : ""));
      const row = el("div", "card-row");
      row.appendChild(el("div", "title", tp.title));
      const del = el("button", "danger", "×");
      del.onclick = async (e) => { e.stopPropagation(); await api("/api/ai/topics/" + tp.id, { method:"DELETE" }); if (activeTopicId === tp.id) { activeTopicId = 0; $("aiMsgList").innerHTML = ""; } loadAiTopics(); };
      row.appendChild(del);
      c.appendChild(row);
      c.appendChild(el("div", "meta", fmtTime(tp.updatedAt)));
      c.onclick = () => loadAiTopicMessages(tp.id);
      list.appendChild(c);
    });
  }

  async function loadAiTopicMessages(topicId) {
    activeTopicId = topicId;
    const d = await api("/api/ai/topics/" + topicId);
    const list = $("aiMsgList"); list.innerHTML = "";
    (d.messages || []).forEach((m) => {
      const b = el("div", "bubble " + (m.role === "USER" ? "out" : "in"));
      appendLinkifiedText(b, m.text);
      list.appendChild(b);
    });
    list.scrollTop = list.scrollHeight;
  }

  async function sendAiAsk() {
    const q = $("aiDraft").value.trim(); if (!q) return;
    $("aiDraft").value = "";
    $("aiStopBtn").classList.remove("hidden");
    const list = $("aiMsgList");
    const userB = el("div", "bubble out"); userB.textContent = q; list.appendChild(userB);
    list.scrollTop = list.scrollHeight;
    try {
      const r = await api("/api/ai/ask", { method:"POST", body:JSON.stringify({ topicId: activeTopicId, question: q }) });
      activeTopicId = r.topicId || activeTopicId;
      await loadAiTopics();
      await loadAiTopicMessages(activeTopicId);
    } catch (e) {
      const errB = el("div", "bubble in"); errB.textContent = "Error: " + e.message; list.appendChild(errB);
    } finally {
      $("aiStopBtn").classList.add("hidden");
    }
  }

  async function loadScheduleAndWatches() {
    const [sch, rw] = await Promise.all([api("/api/scheduled"), api("/api/reply-watches")]);
    const area = $("scheduleArea"); area.innerHTML = "";
    const addBtn = el("button", "primary", "+ " + t("schedule"));
    addBtn.style.alignSelf = "flex-start";
    addBtn.onclick = () => openScheduleModal();
    area.appendChild(addBtn);

    area.appendChild(el("h3", null, t("watch") + " (" + (rw.watches || []).length + ")"));
    (rw.watches || []).forEach((w) => {
      const c = el("div", "card");
      const r = el("div", "card-row");
      r.appendChild(el("div", "title", w.displayName + " (" + w.address + ")"));
      const stop = el("button", "danger", t("stop"));
      stop.onclick = async () => { await api("/api/reply-watches/" + w.threadId, { method:"DELETE" }); loadScheduleAndWatches(); };
      r.appendChild(stop);
      c.appendChild(r);
      if (w.hasReceivedReply) c.appendChild(el("div", "badge warn", w.lastReplyBody || "Unread reply!"));
      area.appendChild(c);
    });

    area.appendChild(el("h3", null, t("schedule") + " (" + (sch.items || []).length + ")"));
    (sch.items || []).forEach((it) => {
      const c = el("div", "card");
      const r = el("div", "card-row");
      r.appendChild(el("div", "title", it.displayName + " — " + it.status));
      r.appendChild(el("div", "meta", fmtTime(it.scheduledAtMs)));
      c.appendChild(r);
      c.appendChild(el("div", "snippet", it.body));
      const acts = el("div", "bubble-actions");
      const btns = el("span");
      if (it.status === "PENDING") {
        const sn = el("button", "primary", t("sendNow"));
        sn.onclick = async () => { await api("/api/scheduled/" + it.id + "/send-now", { method:"POST" }); loadScheduleAndWatches(); };
        btns.appendChild(sn);
      }
      const dl = el("button", "danger", t("del"));
      dl.onclick = async () => { await api("/api/scheduled/" + it.id, { method:"DELETE" }); loadScheduleAndWatches(); };
      btns.appendChild(dl);
      acts.appendChild(btns);
      c.appendChild(acts);
      area.appendChild(c);
    });
  }

  async function loadSettings() {
    const [s, st] = await Promise.all([api("/api/settings"), api("/api/status")]);
    const area = $("settingsArea"); area.innerHTML = "";
    const grid = el("div", "grid");

    const gen = el("div", "setting-card");
    gen.appendChild(el("div", "title", "General"));
    const langSel = el("select");
    [["SYSTEM","System"],["PERSIAN","فارسی"],["ENGLISH","English"]].forEach(([v,l]) => { const o=el("option",null,l); o.value=v; langSel.appendChild(o); });
    langSel.value = s.language;
    const sortSel = el("select");
    [["UNREAD_FIRST",t("sortUnread")],["NEWEST_FIRST",t("sortNewest")],["OLDEST_FIRST",t("sortOldest")],["NAME_ASC",t("sortName")]].forEach(([v,l]) => { const o=el("option",null,l); o.value=v; sortSel.appendChild(o); });
    sortSel.value = s.smsSortOrder;
    const saveGen = el("button", "primary", t("save"));
    saveGen.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({ language: langSel.value, smsSortOrder: sortSel.value }) });
      isFa = langSel.value === "PERSIAN" || (langSel.value === "SYSTEM" && isFa);
      applyLangAndLabels(); toast(t("sent"));
    };
    gen.appendChild(langSel); gen.appendChild(sortSel); gen.appendChild(saveGen);
    grid.appendChild(gen);

    const statusCard = el("div", "setting-card");
    statusCard.appendChild(el("div", "title", "Device Status"));
    statusCard.appendChild(el("div", "meta", "SMS Permissions: " + (st.hasSmsPermissions ? "ON" : "OFF")));
    statusCard.appendChild(el("div", "meta", "Default SMS App: " + (st.isDefaultSmsApp ? "ON" : "OFF")));
    statusCard.appendChild(el("div", "meta", "Notification Access: " + (st.isNotificationListenerEnabled ? "ON" : "OFF")));
    statusCard.appendChild(el("div", "meta", "Local AI: " + (st.activeLocalModelName || "—")));
    grid.appendChild(statusCard);

    const aiCard = el("div", "setting-card");
    aiCard.appendChild(el("div", "title", "AI Mode & Offload"));
    const modeSel = el("select");
    [["CLOUD_WITH_LOCAL_FALLBACK","Cloud + Local Fallback"],["LOCAL_ONLY","Local Only"],["CLOUD_ONLY","Cloud Only"]].forEach(([v,l]) => { const o=el("option",null,l); o.value=v; modeSel.appendChild(o); });
    modeSel.value = s.localAiMode;
    const offInp = el("input"); offInp.type = "number"; offInp.min = "0"; offInp.max = "120"; offInp.value = String(s.localAiIdleOffloadMinutes);
    const saveAi = el("button", "primary", t("save"));
    saveAi.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({ localAiMode: modeSel.value, localAiIdleOffloadMinutes: Number(offInp.value)||0 }) });
      toast(t("sent"));
    };
    aiCard.appendChild(modeSel); aiCard.appendChild(offInp); aiCard.appendChild(saveAi);
    grid.appendChild(aiCard);

    area.appendChild(grid);
  }

  // Event wiring
  $("loginBtn").onclick = async () => {
    $("loginErr").textContent = "";
    try {
      const data = await api("/api/auth/login", { method:"POST", body:JSON.stringify({ pin: $("pinInput").value.trim() }) });
      authToken = data.token;
      isFa = !!data.isPersian;
      $("pinInput").value = "";
      showApp();
    } catch (e) { $("loginErr").textContent = e.message; }
  };
  $("pinInput").addEventListener("keydown", (e) => { if (e.key === "Enter") $("loginBtn").click(); });
  $("logoutBtn").onclick = async () => { await api("/api/auth/logout", { method:"POST" }).catch(()=>{}); authToken = ""; showLogin(); };
  $("themeToggleBtn").onclick = () => {
    theme = theme === "dark" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", theme);
  };
  document.querySelectorAll("#navBar button").forEach((b) => { b.onclick = () => switchTab(b.dataset.tab); });
  $("smsSortSelect").onchange = () => loadConversations();
  $("markAllSmsBtn").onclick = async () => { await api("/api/sms/read-all", { method:"POST" }); toast(t("sent")); loadConversations(); };
  $("newSmsBtn").onclick = () => openNewSmsModal();
  $("threadBackBtn").onclick = () => $("tab-messages").classList.remove("in-thread");
  $("threadWatchBtn").onclick = async () => {
    if (!currentThread) return;
    await api("/api/reply-watches/toggle", { method:"POST", body:JSON.stringify({ threadId: currentThread.threadId, address: currentThread.address, displayName: currentThread.displayName }) });
    openThread(currentThread.threadId);
  };
  $("threadPinBtn").onclick = async () => {
    if (!currentThread) return;
    await api("/api/threads/" + currentThread.threadId + "/pin", { method:"POST", body:JSON.stringify({ pinned: true }) });
    toast(t("sent")); loadConversations();
  };
  $("threadExportBtn").onclick = () => {
    if (!currentThread) return;
    api("/api/export/thread/" + currentThread.threadId + "?format=JSON").then((d) => {
      const blob = new Blob([JSON.stringify(d, null, 2)], { type:"application/json" });
      const a = el("a"); a.href = URL.createObjectURL(blob); a.download = "sms_thread_" + currentThread.threadId + ".json"; a.click();
    });
  };
  $("threadDeleteBtn").onclick = async () => {
    if (!currentThread || !confirm(t("confirmDel"))) return;
    await api("/api/threads/" + currentThread.threadId, { method:"DELETE" });
    currentThread = null; $("tab-messages").classList.remove("in-thread"); $("msgList").innerHTML = "";
    loadConversations();
  };
  $("qrToggleBtn").onclick = () => $("quickReplyBar").classList.toggle("hidden");
  $("openScheduleBtn").onclick = () => openScheduleModal(currentThread?.address || "", currentThread?.threadId || 0);
  $("sendSmsBtn").onclick = async () => {
    const txt = $("smsDraft").value.trim();
    if (!currentThread || !txt) return;
    $("smsDraft").value = "";
    await api("/api/sms/send", { method:"POST", body:JSON.stringify({ threadId: currentThread.threadId, address: currentThread.address, body: txt }) });
    openThread(currentThread.threadId);
  };
  $("searchFiltersToggle").onclick = () => $("searchFiltersBox").classList.toggle("hidden");
  $("searchGoBtn").onclick = () => runSearch();
  $("searchInput").addEventListener("keydown", (e) => { if (e.key === "Enter") runSearch(); });
  $("notifFiltersToggle").onclick = () => $("notifFiltersBox").classList.toggle("hidden");
  $("notifRefreshBtn").onclick = () => loadNotifications();
  $("notifQuery").oninput = () => loadNotifications();
  $("notifUnreadOnly").onchange = () => loadNotifications();
  $("notifCategory").onchange = () => loadNotifications();
  $("notifReadAllBtn").onclick = async () => { await api("/api/notifications/read-all", { method:"POST" }); loadNotifications(); };
  $("notifClearAllBtn").onclick = async () => { if (!confirm(t("confirmDel"))) return; await api("/api/notifications", { method:"DELETE" }); loadNotifications(); };
  $("aiNewTopicBtn").onclick = () => { activeTopicId = 0; $("aiMsgList").innerHTML = ""; $("aiDraft").focus(); };
  $("aiSendBtn").onclick = () => sendAiAsk();
  $("aiStopBtn").onclick = async () => { await api("/api/ai/stop", { method:"POST" }); $("aiStopBtn").classList.add("hidden"); };

  bindScrollToBottomButtons();
  setInterval(() => { if (authToken) loadStatus(); }, 8000);
})();
</script>
</body>
</html>
""".trimIndent()
}
