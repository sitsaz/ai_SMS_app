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
  --ok:#059669;--ok-soft:#d1fae5;--warn:#b45309;--warn-soft:#fef3c7;--radius:14px;
}
[data-theme="dark"]{
  --bg:#0e1218;--surface:#161c25;--surface2:#1e2633;--surface3:#283244;
  --text:#eef2f7;--muted:#9aa6ba;--primary:#60a5fa;--primary-fg:#081224;
  --primary-soft:#1d345c;--danger:#f87171;--danger-soft:#4a1d1d;--border:#2b3648;
  --ok:#34d399;--ok-soft:#143d2d;--warn:#fbbf24;--warn-soft:#453109;
}
*{box-sizing:border-box}
html,body{margin:0;height:100%;font-family:system-ui,-apple-system,"Vazirmatn","Segoe UI",Roboto,sans-serif;background:var(--bg);color:var(--text)}
button,input,select,textarea{font:inherit;color:inherit}
button{cursor:pointer;border:1px solid transparent;background:var(--surface2);padding:7px 11px;border-radius:10px;transition:filter .15s}
button:hover{filter:brightness(.96)}
button.primary{background:var(--primary);color:var(--primary-fg);font-weight:600}
button.danger{background:var(--danger-soft);color:var(--danger)}
button.ghost{background:transparent;border-color:var(--border)}
button.chip{border-radius:999px;padding:5px 11px;font-size:.82rem;border:1px solid var(--border);background:var(--surface2)}
button.chip.active{background:var(--primary-soft);color:var(--primary);border-color:var(--primary)}
input,select,textarea{background:var(--surface);border:1px solid var(--border);border-radius:10px;padding:8px 10px;outline:none;unicode-bidi:plaintext}
input:focus,select:focus,textarea:focus{border-color:var(--primary)}
textarea{unicode-bidi:plaintext;text-align:start;line-height:1.55}
.phone{direction:ltr;unicode-bidi:isolate;display:inline-block;font-variant-numeric:tabular-nums}
.bidi{unicode-bidi:plaintext;text-align:start}
.hidden{display:none !important}
.login-wrap{min-height:100vh;display:flex;align-items:center;justify-content:center;padding:20px}
.login-card{width:100%;max-width:380px;background:var(--surface);border:1px solid var(--border);border-radius:20px;padding:28px;box-shadow:0 12px 36px rgba(0,0,0,.08);text-align:center}
.login-card h1{margin:0 0 8px;font-size:1.35rem}
.login-card p{margin:0 0 18px;color:var(--muted);font-size:.92rem}
.login-card input{width:100%;text-align:center;font-size:1.25rem;letter-spacing:4px;margin-bottom:12px;direction:ltr}
.err{color:var(--danger);font-size:.86rem;min-height:20px;margin-top:8px}
.app{display:flex;flex-direction:column;height:100vh}
.topbar{display:flex;align-items:center;gap:8px;padding:9px 14px;background:var(--surface);border-bottom:1px solid var(--border);flex-wrap:wrap}
.brand{font-weight:700;font-size:1.02rem;margin-inline-end:6px}
.nav{display:flex;gap:4px;flex-wrap:wrap;flex:1}
.nav button{background:transparent;font-size:.88rem;padding:7px 10px;border-radius:10px}
.nav button.active{background:var(--primary-soft);color:var(--primary);font-weight:600}
.telemetry-wrap{display:flex;align-items:center;gap:6px}
.telemetry-pill{font-size:.76rem;background:var(--surface2);padding:5px 10px;border-radius:999px;color:var(--muted);display:flex;gap:8px;align-items:center;direction:ltr}
.main{flex:1;overflow:hidden;position:relative;display:flex}
.panel{flex:1;display:flex;flex-direction:column;overflow:hidden;min-width:0;width:100%}
.scroll-wrap{flex:1;position:relative;overflow:hidden;display:flex;flex-direction:column}
.scroll-area{flex:1;overflow-y:auto;padding:14px;display:flex;flex-direction:column;gap:10px}
.scroll-nav-btns{position:absolute;bottom:14px;inset-inline-end:14px;display:flex;flex-direction:column;gap:6px;z-index:10;pointer-events:none}
.scroll-down-btn,.scroll-up-btn{width:36px;height:36px;border-radius:50%;background:var(--primary-soft);color:var(--primary);border:1px solid var(--primary);box-shadow:0 4px 12px rgba(0,0,0,.15);display:flex;align-items:center;justify-content:center;font-size:1.05rem;padding:0;opacity:0;pointer-events:none;transition:opacity .2s}
.scroll-down-btn.show,.scroll-up-btn.show{opacity:1;pointer-events:auto}
.bulk-preview-box{background:var(--surface2);border:1px solid var(--border);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:6px}
.bulk-preview-text{white-space:pre-wrap;unicode-bidi:plaintext;text-align:start;line-height:1.65;font-size:.93rem}
.bulk-table-wrap{overflow-x:auto;border:1px solid var(--border);border-radius:10px;max-height:240px}
.bulk-table{width:100%;border-collapse:collapse;font-size:.82rem}
.bulk-table th,.bulk-table td{padding:6px 9px;border-bottom:1px solid var(--border);border-inline-end:1px solid var(--border);text-align:start;white-space:nowrap}
.bulk-table th{background:var(--surface2);font-weight:600;position:sticky;top:0}
#bulkArea{padding-bottom:96px}
.bulk-subtabs{display:flex;gap:8px;flex-wrap:wrap;align-items:center}
.stat-pills{display:flex;gap:6px;flex-wrap:wrap;align-items:center}
.retry-log{margin-top:8px;padding:8px 10px;border-radius:10px;background:var(--surface2);border:1px solid var(--border);display:flex;flex-direction:column;gap:5px;font-size:.82rem}
.retry-log-entry{display:flex;gap:8px;align-items:flex-start;justify-content:space-between;flex-wrap:wrap;border-top:1px dashed var(--border);padding-top:4px}
.retry-log-entry:first-child{border-top:none;padding-top:0}
.split{display:flex;flex:1;overflow:hidden;width:100%}
.split-list{width:340px;max-width:36%;border-inline-end:1px solid var(--border);display:flex;flex-direction:column;overflow:hidden;background:var(--surface)}
.split-detail{flex:1;display:flex;flex-direction:column;overflow:hidden;min-width:0}
@media(max-width:820px){
  .split-list{width:100%;max-width:100%}
  .split.in-thread .split-list{display:none}
  .split:not(.in-thread) .split-detail{display:none}
}
.toolbar{display:flex;gap:8px;padding:10px 14px;background:var(--surface);border-bottom:1px solid var(--border);align-items:center;flex-wrap:wrap}
.toolbar input,.toolbar select{font-size:.88rem}
.card{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);padding:12px 14px;cursor:pointer;display:flex;flex-direction:column;gap:5px}
.card:hover{border-color:var(--primary)}
.card.selected{background:var(--primary-soft);border-color:var(--primary)}
.card-row{display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap}
.title{font-weight:600;font-size:.95rem;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;unicode-bidi:plaintext}
.meta{font-size:.76rem;color:var(--muted)}
.snippet{font-size:.87rem;color:var(--muted);display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;word-break:break-word;unicode-bidi:plaintext;text-align:start}
.badge{background:var(--primary);color:var(--primary-fg);font-size:.72rem;border-radius:999px;padding:2px 8px;font-weight:600;display:inline-flex;align-items:center;gap:4px}
.badge.ok{background:var(--ok-soft);color:var(--ok)}
.badge.warn{background:var(--warn-soft);color:var(--warn)}
.badge.danger{background:var(--danger-soft);color:var(--danger)}
.badge.soft{background:var(--primary-soft);color:var(--primary)}
.bubble{max-width:82%;padding:10px 13px;border-radius:16px;background:var(--surface);border:1px solid var(--border);display:flex;flex-direction:column;gap:6px;word-break:break-word}
.bubble.out{align-self:flex-start;background:var(--primary-soft);border-color:transparent}
.bubble.in{align-self:flex-end}
html[dir="ltr"] .bubble.out{align-self:flex-end}
html[dir="ltr"] .bubble.in{align-self:flex-start}
.bubble-text{white-space:pre-wrap;unicode-bidi:plaintext;text-align:start;line-height:1.6}
.bubble-actions{display:flex;gap:6px;align-items:center;justify-content:space-between;font-size:.73rem;color:var(--muted);flex-wrap:wrap}
.bubble-actions button{padding:3px 7px;font-size:.74rem;background:transparent}
.bubble a,.link-chip{color:var(--primary);text-decoration:underline;direction:ltr;unicode-bidi:isolate}
.link-row{display:flex;flex-wrap:wrap;gap:6px;margin-top:4px}
.link-chip{display:inline-flex;align-items:center;gap:4px;background:var(--primary-soft);border:1px solid var(--border);padding:4px 9px;border-radius:999px;font-size:.78rem;text-decoration:none;max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.composer-wrap{background:var(--surface);border-top:1px solid var(--border);display:flex;flex-direction:column}
.composer-tools{display:flex;align-items:center;gap:6px;padding:6px 12px 0;justify-content:space-between}
.composer-tools-left{display:flex;align-items:center;gap:6px}
.composer{display:flex;gap:8px;padding:8px 12px 10px;align-items:flex-end}
.composer textarea{flex:1;min-height:64px;max-height:190px;resize:vertical;padding:10px 12px;font-size:.96rem;unicode-bidi:plaintext;text-align:start}
.qr-bar{display:flex;gap:6px;padding:6px 12px;overflow-x:auto;background:var(--surface2);border-top:1px solid var(--border)}
.filters-box{display:flex;gap:8px;padding:10px 14px;background:var(--surface2);border-bottom:1px solid var(--border);flex-wrap:wrap;align-items:center}
.empty{margin:auto;text-align:center;color:var(--muted);padding:32px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:14px}
.setting-card{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);padding:15px;display:flex;flex-direction:column;gap:10px}
.setting-card label.field{display:flex;flex-direction:column;gap:4px;font-size:.83rem;color:var(--muted)}
.setting-row{display:flex;align-items:center;justify-content:space-between;gap:10px;font-size:.88rem}
.progress-bar{width:100%;height:8px;background:var(--surface3);border-radius:999px;overflow:hidden}
.progress-bar>div{height:100%;background:var(--primary);transition:width .25s}
.chip-row{display:flex;gap:6px;flex-wrap:wrap;align-items:center}
.toast{position:fixed;bottom:18px;inset-inline-start:18px;background:var(--text);color:var(--bg);padding:9px 14px;border-radius:10px;font-size:.86rem;z-index:80;box-shadow:0 8px 24px rgba(0,0,0,.2)}
.live-stack{position:fixed;top:64px;inset-inline-end:16px;display:flex;flex-direction:column;gap:8px;z-index:75;width:min(360px,calc(100vw - 32px));pointer-events:none}
.live-toast{pointer-events:auto;background:var(--surface);border:1px solid var(--primary);border-inline-start:4px solid var(--primary);border-radius:14px;padding:10px 12px;box-shadow:0 10px 28px rgba(0,0,0,.18);cursor:pointer;display:flex;flex-direction:column;gap:4px}
.live-toast-head{display:flex;justify-content:space-between;align-items:center;gap:8px;font-size:.82rem;font-weight:700}
.live-toast-body{font-size:.84rem;color:var(--muted);unicode-bidi:plaintext;text-align:start;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
.modal-bg{position:fixed;inset:0;background:rgba(0,0,0,.45);display:flex;align-items:center;justify-content:center;padding:16px;z-index:60}
.modal{width:100%;max-width:460px;max-height:90vh;overflow-y:auto;background:var(--surface);border-radius:18px;padding:20px;border:1px solid var(--border);display:flex;flex-direction:column;gap:10px}
.modal h3{margin:0}
.drawer-bg{position:fixed;inset:0;background:rgba(0,0,0,.35);display:flex;justify-content:flex-end;z-index:55}
html[dir="rtl"] .drawer-bg{justify-content:flex-start}
.drawer{width:min(460px,100vw);height:100%;background:var(--surface);border-inline-start:1px solid var(--border);display:flex;flex-direction:column;box-shadow:-12px 0 36px rgba(0,0,0,.18)}
.drawer-head{display:flex;align-items:center;justify-content:space-between;gap:8px;padding:12px 14px;border-bottom:1px solid var(--border)}
.drawer-sub{font-size:.78rem;color:var(--muted);unicode-bidi:plaintext}
.call-link{display:inline-flex;align-items:center;gap:4px;padding:6px 10px;border-radius:10px;background:var(--ok-soft);color:var(--ok);text-decoration:none;font-size:.84rem;font-weight:600}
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
      <button data-tab="categories"></button>
      <button data-tab="search"></button>
      <button data-tab="notifications"></button>
      <button data-tab="ai"></button>
      <button data-tab="bulk"></button>
      <button data-tab="schedule"></button>
      <button data-tab="settings"></button>
    </nav>
    <div class="telemetry-wrap">
      <div class="telemetry-pill" id="telemetryPill"></div>
      <button id="offloadModelBtn" class="ghost hidden" style="padding:4px 9px;font-size:.76rem;border-radius:999px"></button>
    </div>
    <button id="browserAlertsBtn" class="ghost" title="Browser alerts">🔔</button>
    <button id="themeToggleBtn" class="ghost" title="Theme">◐</button>
    <button id="logoutBtn" class="ghost"></button>
  </header>

  <main class="main">
    <!-- Messages (Full-screen split view) -->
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
          <div style="flex:1;min-width:0;cursor:pointer" id="threadHeaderInfo">
            <div id="threadTitle" class="title bidi">—</div>
            <div id="threadSub" class="meta"></div>
          </div>
          <a id="threadCallLink" class="call-link hidden" href="tel:">📞</a>
          <button id="threadCopyPhoneBtn" class="ghost hidden" title="Copy number">⧉</button>
          <button id="threadAskAiBtn" class="chip active hidden"></button>
          <button id="threadWatchBtn" class="chip"></button>
          <button id="threadMuteBtn" class="chip"></button>
          <button id="threadPinBtn" class="ghost"></button>
          <button id="threadExportBtn" class="ghost"></button>
          <button id="threadDeleteBtn" class="danger"></button>
        </div>
        <div class="scroll-wrap">
          <div id="msgList" class="scroll-area"></div>
          <button class="scroll-down-btn" data-scroll="msgList" title="Scroll down">↓</button>
        </div>
        <div id="quickReplyBar" class="qr-bar hidden"></div>
        <div class="composer-wrap">
          <div class="composer-tools">
            <div class="composer-tools-left">
              <button id="qrToggleBtn" class="ghost" title="Quick replies">⚡</button>
              <button id="openScheduleBtn" class="ghost" title="Schedule">⏱</button>
            </div>
            <span id="draftCharCount" class="meta phone">0</span>
          </div>
          <div class="composer">
            <textarea id="smsDraft" rows="2" dir="auto"></textarea>
            <button id="sendSmsBtn" class="primary" style="min-height:48px;padding-inline:18px"></button>
          </div>
        </div>
      </div>
    </section>

    <!-- Categories -->
    <section id="tab-categories" class="panel hidden">
      <div class="scroll-wrap">
        <div id="categoriesArea" class="scroll-area"></div>
        <button class="scroll-down-btn" data-scroll="categoriesArea" title="Scroll down">↓</button>
      </div>
    </section>

    <!-- Search -->
    <section id="tab-search" class="panel hidden">
      <div class="toolbar">
        <input id="searchInput" dir="auto" style="flex:1;min-width:180px"/>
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
        <input id="notifQuery" dir="auto" style="min-width:180px" placeholder="Filter..."/>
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

    <!-- AI Chat (must start hidden!) -->
    <section id="tab-ai" class="split hidden">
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
          <textarea id="aiDraft" rows="2" dir="auto"></textarea>
          <button id="aiStopBtn" class="danger hidden"></button>
          <button id="aiSendBtn" class="primary" style="min-height:48px"></button>
        </div>
      </div>
    </section>

    <!-- Bulk SMS -->
    <section id="tab-bulk" class="panel hidden">
      <div class="scroll-wrap">
        <div id="bulkArea" class="scroll-area"></div>
        <button class="scroll-down-btn" data-scroll="bulkArea" title="Scroll down">↓</button>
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

<!-- Thread AI Drawer -->
<div id="threadAiDrawerBg" class="drawer-bg hidden">
  <div class="drawer" role="dialog" aria-label="Ask AI about this chat">
    <div class="drawer-head">
      <div style="min-width:0">
        <div class="title" id="threadAiTitle"></div>
        <div class="drawer-sub" id="threadAiSub"></div>
      </div>
      <div style="display:flex;gap:6px">
        <button id="threadAiResetBtn" class="ghost">↻</button>
        <button id="threadAiCloseBtn" class="ghost">✕</button>
      </div>
    </div>
    <div class="scroll-wrap">
      <div id="threadAiMsgList" class="scroll-area"></div>
    </div>
    <div class="composer">
      <textarea id="threadAiDraft" rows="2" dir="auto"></textarea>
      <button id="threadAiStopBtn" class="danger hidden"></button>
      <button id="threadAiSendBtn" class="primary" style="min-height:48px"></button>
    </div>
  </div>
</div>

<div id="liveStack" class="live-stack"></div>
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
  let categoriesCache = [];
  let selectedCategoryId = 0;
  let scanPollTimer = null;
  let bulkPollTimer = null;
  let bulkMode = "text";
  let bulkTable = null;
  let bulkPhoneCol = 0;
  let bulkRawText = "";
  let bulkTemplate = "";
  let bulkDeduplicate = true;
  let bulkDelayMs = 800;
  let bulkSubTab = "send";
  let bulkReports = [];
  let bulkReportDetail = null;
  let bulkReportFilter = "ALL";
  let bulkRetryEnabled = false;
  let bulkRetryIntervalSec = 60;
  let bulkRetryMax = 2;
  let bulkRetryDefaultsLoaded = false;
  let bulkPreviewIdx = 0;
  let bulkPreviewItems = [];
  let bulkPreviewTotal = 0;
  let bulkStatus = { isRunning: false, activeCampaignId: -1, totalCount: 0, processedCount: 0, sentCount: 0, failedCount: 0, progress: 0, currentPhone: "", lastMessage: "", results: [] };
  let activeTopicId = 0;
  let threadAiTopicId = 0;
  let theme = "light";
  let lastSmsId = 0;
  let lastNotifId = 0;
  let eventsInitialized = false;
  let browserNotifsEnabled = false;

  const T = {
    fa: {
      messages:"پیامک‌ها", categories:"دسته‌بندی", search:"جستجو", notifications:"اعلان‌ها", ai:"هوش مصنوعی",
      bulk:"ارسال گروهی", schedule:"زمان‌بندی", settings:"تنظیمات", logout:"خروج",
      offloadRam:"تخلیه رم", offloadDone:"مدل از حافظه رم تخلیه شد",
      scrollTop:"رفتن به بالا", scrollBottom:"رفتن به پایین",
      bulkTitle:"ارسال پیامک گروهی پیشرفته",
      bulkModeText:"لیست متنی شماره‌ها", bulkModeFile:"فایل اکسل / CSV",
      bulkPhonesHint:"هر شماره را در یک خط یا با ویرگول جدا کنید...",
      bulkDedup:"حذف شماره‌های تکراری",
      bulkPickFile:"انتخاب فایل (.xlsx / .csv / .tsv)",
      bulkFileHint:"فایل اکسل با ستون‌های دلخواه (مثلاً شماره تلفن، نام، شرکت، رتبه) را انتخاب کنید.",
      bulkClearFile:"حذف فایل",
      bulkRows:"ردیف", bulkCols:"ستون",
      bulkPhoneCol:"ستون شماره تلفن:",
      bulkPlaceholders:"برای درج متغیر در متن پیامک روی هر ستون بزنید:",
      bulkTemplateLabel:"قالب متن پیامک",
      bulkTemplateHint:"مثال: {نام} گرامی سلام، شرکت شما {شرکت} و رتبه شما {رتبه} است.",
      bulkPreview:"پیش‌نمایش پیام اختصاصی هر ردیف",
      bulkDelay:"فاصله بین هر پیام (ثانیه):",
      bulkTabSend:"ارسال جدید", bulkTabReports:"گزارش‌ها",
      bulkPlainMsgLabel:"متن پیامک (یکسان برای همه شماره‌ها)",
      bulkPlainMsgHint:"متن پیامکی که برای تمام شماره‌های لیست ارسال می‌شود...",
      bulkPlainModeNote:"در حالت لیست متنی امکان استفاده از متغیرهای {} وجود ندارد و دقیقاً یک متن یکسان برای همه شماره‌ها ارسال می‌شود.",
      bulkRetryTitle:"تکرار خودکار ارسال ناموفق‌ها",
      bulkReportsEmpty:"هنوز گزارش ارسال گروهی ثبت نشده است.",
      bulkTotal:"کل", bulkDelivered:"تحویل‌شده", bulkRetrying:"در صف تکرار", bulkRetried:"تکرارشده", bulkPending:"در انتظار",
      bulkRetryFailedNow:"تلاش مجدد ناموفق‌ها", bulkViewReport:"مشاهده گزارش",
      bulkExportCsv:"خروجی CSV", bulkExportTxt:"خروجی TXT",
      bulkBackToList:"بازگشت به لیست", bulkAttemptLog:"تاریخچه تلاش‌ها", bulkAll:"همه", bulkAttempts:"تلاش",
      bulkSend:"شروع ارسال گروهی", bulkStop:"توقف ارسال",
      bulkConfirm:"پیامک به این تعداد مخاطب ارسال شود؟",
      bulkNoRecipients:"مخاطب یا متن معتبری وارد نشده است.",
      bulkSent:"موفق", bulkFailed:"ناموفق", bulkResults:"گزارش ارسال",
      bulkClearResults:"پاک کردن گزارش",
      bulkRefreshPreview:"به‌روزرسانی پیش‌نمایش",
      sortUnread:"خوانده‌نشده‌ها اول", sortNewest:"جدید به قدیم", sortOldest:"قدیم به جدید", sortName:"نام (الف تا ی)",
      markAllRead:"خواندن همه", newSms:"پیام جدید", send:"ارسال", writeMsg:"متن پیامک را بنویسید...",
      filters:"فیلترها", go:"جستجو", clearAll:"پاک کردن همه",
      watch:"انتظار پاسخ", watching:"در حال انتظار", mute:"بی‌صدا کردن", muted:"بی‌صدا شده", unmute:"لغو بی‌صدا",
      noMuted:"مخاطب بی‌صدایی ثبت نشده است.",
      pin:"سنجاق", unpin:"حذف سنجاق",
      del:"حذف", exp:"خروجی", fwd:"فوروارد", copy:"کپی", call:"تماس",
      askAiChat:"پرسش از هوش مصنوعی درباره این گفتگو",
      aiNew:"چت جدید", aiHint:"سوال درباره پیامک‌ها یا اعلان‌ها...", stop:"توقف",
      noData:"موردی یافت نشد", copied:"کپی شد", phoneCopied:"شماره تلفن کپی شد", sent:"انجام شد",
      confirmDel:"حذف شود؟", cancel:"انصراف", ok:"تایید", save:"ذخیره", reset:"بازنشانی",
      sendNow:"ارسال الان", recipient:"شماره مقصد", body:"متن پیام", when:"زمان ارسال",
      catAssign:"دسته‌بندی", catRemove:"حذف دسته‌بندی", catNew:"دسته جدید", catRename:"تغییر نام",
      catAll:"همه", catName:"نام دسته", catDesc:"توضیحات (اختیاری)", catAi:"هوش مصنوعی", catManual:"دستی",
      catScanTitle:"بررسی خودکار پیامک‌ها با هوش مصنوعی", catScanBtn:"شروع بررسی", catStopBtn:"توقف بررسی",
      catReclassify:"بررسی مجدد پیامک‌های قبلاً دسته‌بندی‌شده",
      rangeAll:"همه زمان‌ها", range7:"۷ روز اخیر", range30:"۳۰ روز اخیر", range90:"۹۰ روز اخیر",
      liveNewSms:"پیامک جدید", liveNewNotif:"اعلان جدید", browserAlertsOn:"هشدار مرورگر فعال شد",
      browserAlertsOff:"هشدار مرورگر غیرفعال است", openLinks:"لینک‌ها",
      secGeneral:"عمومی و ظاهر", secNotif:"اعلان‌ها و فیلترها", secWatch:"انتظار پاسخ",
      secMuted:"مخاطبین بی‌صدا (میوت)", secAutoRetry:"تکرار خودکار پیامک‌های ناموفق",
      retryEnable:"فعال‌سازی تکرار خودکار", retryIntervalSec:"فاصله بین هر تکرار (ثانیه)", retryMaxCount:"حداکثر دفعات تکرار",
      secQuick:"پاسخ‌های سریع", secCloudAi:"هوش مصنوعی ابری (API)", secLocalAi:"هوش مصنوعی محلی (لوکال)",
      secTopicCat:"دسته‌بندی موضوعی خودکار", secBackup:"پشتیبان‌گیری", secStatus:"وضعیت دستگاه",
      apiKeySet:"کلید API تنظیم شده است (برای حفظ، خالی بگذارید)", apiKeyMissing:"کلید API تنظیم نشده است",
      clearKey:"پاک کردن کلید"
    },
    en: {
      messages:"Messages", categories:"Categories", search:"Search", notifications:"Alerts", ai:"AI Chat",
      bulk:"Bulk SMS", schedule:"Scheduled", settings:"Settings", logout:"Sign out",
      offloadRam:"Unload RAM", offloadDone:"Model unloaded from RAM",
      scrollTop:"Scroll to top", scrollBottom:"Scroll to bottom",
      bulkTitle:"Advanced Bulk SMS",
      bulkModeText:"Text Phone List", bulkModeFile:"Excel / CSV File",
      bulkPhonesHint:"Enter one phone number per line or separated by commas...",
      bulkDedup:"Remove duplicate numbers",
      bulkPickFile:"Choose File (.xlsx / .csv / .tsv)",
      bulkFileHint:"Upload an Excel or CSV file with N columns (e.g. Phone, Name, Company, Rank).",
      bulkClearFile:"Clear file",
      bulkRows:"rows", bulkCols:"columns",
      bulkPhoneCol:"Phone number column:",
      bulkPlaceholders:"Click a column to insert its placeholder:",
      bulkTemplateLabel:"Message template",
      bulkTemplateHint:"Example: Hello {Name}, your company is {Company} and rank is {Rank}.",
      bulkPreview:"Personalized message preview per row",
      bulkDelay:"Delay between messages (seconds):",
      bulkTabSend:"New Campaign", bulkTabReports:"Reports",
      bulkPlainMsgLabel:"Message text (identical for all numbers)",
      bulkPlainMsgHint:"Type the single message sent to every number in the list...",
      bulkPlainModeNote:"Template placeholders {} are disabled in Text List mode; one identical message is sent to all numbers.",
      bulkRetryTitle:"Auto-retry failed / undelivered SMS",
      bulkReportsEmpty:"No bulk SMS reports recorded yet.",
      bulkTotal:"Total", bulkDelivered:"Delivered", bulkRetrying:"Retrying", bulkRetried:"Retried", bulkPending:"Pending",
      bulkRetryFailedNow:"Retry Failed Now", bulkViewReport:"View Report",
      bulkExportCsv:"Export CSV", bulkExportTxt:"Export TXT",
      bulkBackToList:"Back to list", bulkAttemptLog:"Retry History", bulkAll:"All", bulkAttempts:"attempts",
      bulkSend:"Start Bulk Send", bulkStop:"Stop Sending",
      bulkConfirm:"Send SMS to this many recipients?",
      bulkNoRecipients:"No valid recipients or message body.",
      bulkSent:"Sent", bulkFailed:"Failed", bulkResults:"Delivery Log",
      bulkClearResults:"Clear log",
      bulkRefreshPreview:"Refresh preview",
      sortUnread:"Unread first", sortNewest:"Newest first", sortOldest:"Oldest first", sortName:"Name (A–Z)",
      markAllRead:"Mark all read", newSms:"New SMS", send:"Send", writeMsg:"Type a message...",
      filters:"Filters", go:"Search", clearAll:"Clear all",
      watch:"Wait for reply", watching:"Watching", mute:"Mute", muted:"Muted", unmute:"Unmute",
      noMuted:"No muted contacts.",
      pin:"Pin", unpin:"Unpin",
      del:"Delete", exp:"Export", fwd:"Forward", copy:"Copy", call:"Call",
      askAiChat:"Ask AI about this chat",
      aiNew:"New Chat", aiHint:"Ask about your SMS or alerts...", stop:"Stop",
      noData:"Nothing found", copied:"Copied", phoneCopied:"Phone number copied", sent:"Done",
      confirmDel:"Delete this item?", cancel:"Cancel", ok:"Confirm", save:"Save", reset:"Reset",
      sendNow:"Send now", recipient:"Recipient number", body:"Message body", when:"Schedule time",
      catAssign:"Category", catRemove:"Remove category", catNew:"New Category", catRename:"Rename",
      catAll:"All", catName:"Category name", catDesc:"Description (optional)", catAi:"AI", catManual:"Manual",
      catScanTitle:"AI Batch Categorization", catScanBtn:"Scan Messages", catStopBtn:"Stop Scan",
      catReclassify:"Reclassify already categorized messages",
      rangeAll:"All time", range7:"Last 7 days", range30:"Last 30 days", range90:"Last 90 days",
      liveNewSms:"New SMS", liveNewNotif:"New Notification", browserAlertsOn:"Browser notifications enabled",
      browserAlertsOff:"Browser notifications disabled", openLinks:"Links",
      secGeneral:"General & Appearance", secNotif:"Notifications & Filters", secWatch:"Reply Watch",
      secMuted:"Muted Senders", secAutoRetry:"Auto-Retry Undelivered SMS",
      retryEnable:"Enable automatic retry", retryIntervalSec:"Retry interval (seconds)", retryMaxCount:"Max retry attempts",
      secQuick:"Quick Replies", secCloudAi:"Cloud AI (API)", secLocalAi:"Local AI",
      secTopicCat:"AI Topic Categorization", secBackup:"Backup Settings", secStatus:"Device Status",
      apiKeySet:"API key is configured (leave blank to keep)", apiKeyMissing:"API key not configured",
      clearKey:"Clear Key"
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
  const phoneEl = (raw) => {
    const bdi = document.createElement("bdi");
    bdi.dir = "ltr";
    bdi.className = "phone";
    bdi.textContent = String(raw || "");
    return bdi;
  };
  const looksLikePhone = (s) => {
    const clean = String(s || "").trim();
    if (!clean) return false;
    return /^[+\d۰-۹٠-٩][\d۰-۹٠-٩\s\-()]{2,}$/.test(clean);
  };
  const sanitizeDial = (s) => {
    const map = { "۰":"0","۱":"1","۲":"2","۳":"3","۴":"4","۵":"5","۶":"6","۷":"7","۸":"8","۹":"9","٠":"0","١":"1","٢":"2","٣":"3","٤":"4","٥":"5","٦":"6","٧":"7","٨":"8","٩":"9" };
    return String(s || "").replace(/[۰-۹٠-٩]/g, (c) => map[c] || c).replace(/[^\d+]/g, "");
  };
  const safeUrl = (raw) => {
    try {
      const s = String(raw || "").trim().replace(/[.,;:!?)\]}،؛؟»«]+$/, "");
      if (!s) return null;
      const u = new URL(/^https?:\/\//i.test(s) ? s : "https://" + s);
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
  const showLiveAlert = (title, body, onClick, isAlert) => {
    const stack = $("liveStack");
    const card = el("div", "live-toast");
    const head = el("div", "live-toast-head");
    const label = el("span", null, title);
    const close = el("button", "ghost", "×");
    close.style.padding = "0 6px";
    close.onclick = (e) => { e.stopPropagation(); card.remove(); };
    head.appendChild(label); head.appendChild(close);
    card.appendChild(head);
    card.appendChild(el("div", "live-toast-body", body));
    card.onclick = () => { card.remove(); if (onClick) onClick(); };
    stack.prepend(card);
    while (stack.children.length > 4) stack.lastChild.remove();
    setTimeout(() => { if (card.parentNode) card.remove(); }, 9000);
    if (browserNotifsEnabled && "Notification" in window && Notification.permission === "granted") {
      try {
        const n = new Notification(title, { body: String(body || "").slice(0, 180) });
        n.onclick = () => { window.focus(); if (onClick) onClick(); n.close(); };
      } catch {}
    }
    if (isAlert && activeTab === "notifications") loadNotifications();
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
    $("threadAskAiBtn").textContent = "✨ " + t("askAiChat");
    $("threadCallLink").textContent = "📞 " + t("call");
    $("threadAiTitle").textContent = t("askAiChat");
    $("threadAiDraft").placeholder = t("aiHint");
    $("threadAiSendBtn").textContent = t("send");
    $("threadAiStopBtn").textContent = t("stop");
    $("aiNewTopicBtn").textContent = "+ " + t("aiNew");
    $("aiDraft").placeholder = t("aiHint");
    $("aiSendBtn").textContent = t("send");
    $("aiStopBtn").textContent = t("stop");
    $("offloadModelBtn").textContent = "⏏ " + t("offloadRam");
    $("offloadModelBtn").title = t("offloadRam");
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
    const re = /(https?:\/\/[^\s<>()]+|www\.[^\s<>()]+|(?<![@\w/.-])(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+(?:com|ir|org|net|io|me|co|app|info|biz|ai|gov|edu|shop|store|online|site|xyz|ly|gg|dev|tech|tv|news|blog|club|link|click|cc|be|uk|de|fr|ru|tr|ae)(?::\d{2,5})?(?:\/[^\s<>"'\])،؛؟«»]*)?)/gi;
    let last = 0, m;
    while ((m = re.exec(text)) !== null) {
      if (m.index > last) parent.appendChild(document.createTextNode(text.slice(last, m.index)));
      const href = safeUrl(m[0]);
      if (href) {
        const a = el("a", null, m[0]);
        a.href = href; a.target = "_blank"; a.rel = "noopener noreferrer"; a.dir = "ltr";
        a.onclick = (e) => e.stopPropagation();
        parent.appendChild(a);
      } else {
        parent.appendChild(document.createTextNode(m[0]));
      }
      last = m.index + m[0].length;
    }
    if (last < text.length) parent.appendChild(document.createTextNode(text.slice(last)));
  }

  function bindScrollToBottomButtons() {
    document.querySelectorAll(".scroll-down-btn").forEach((downBtn) => {
      const area = $(downBtn.dataset.scroll);
      if (!area) return;
      const wrap = document.createElement("div");
      wrap.className = "scroll-nav-btns";
      const upBtn = document.createElement("button");
      upBtn.type = "button";
      upBtn.className = "scroll-up-btn";
      upBtn.textContent = "↑";
      upBtn.title = t("scrollTop");
      downBtn.type = "button";
      downBtn.title = t("scrollBottom");
      downBtn.parentNode.insertBefore(wrap, downBtn);
      wrap.appendChild(upBtn);
      wrap.appendChild(downBtn);

      let timer;
      const check = () => {
        const dist = area.scrollHeight - area.scrollTop - area.clientHeight;
        const canUp = area.scrollTop > 80;
        const canDown = dist > 80;
        if (canUp || canDown) {
          upBtn.classList.toggle("show", canUp);
          downBtn.classList.toggle("show", canDown);
          clearTimeout(timer);
          timer = setTimeout(() => {
            upBtn.classList.remove("show");
            downBtn.classList.remove("show");
          }, 1800);
        } else {
          upBtn.classList.remove("show");
          downBtn.classList.remove("show");
        }
      };
      area.addEventListener("scroll", check, { passive: true });
      upBtn.addEventListener("click", () => {
        area.scrollTo({ top: 0, behavior: "smooth" });
        upBtn.classList.remove("show");
      });
      downBtn.addEventListener("click", () => {
        area.scrollTo({ top: area.scrollHeight, behavior: "smooth" });
        downBtn.classList.remove("show");
      });
    });
  }

  function autoGrowTextarea(ta) {
    ta.style.height = "auto";
    ta.style.height = Math.min(190, Math.max(64, ta.scrollHeight)) + "px";
  }

  function showLogin() {
    eventsInitialized = false;
    lastSmsId = 0; lastNotifId = 0;
    if (scanPollTimer) { clearInterval(scanPollTimer); scanPollTimer = null; }
    if (bulkPollTimer) { clearInterval(bulkPollTimer); bulkPollTimer = null; }
    $("appView").classList.add("hidden");
    $("loginView").classList.remove("hidden");
    $("pinInput").focus();
  }
  function showApp() {
    $("loginView").classList.add("hidden");
    $("appView").classList.remove("hidden");
    applyLangAndLabels();
    refreshAll();
    pollLiveEvents();
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll("#navBar button").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
    ["messages","categories","search","notifications","ai","bulk","schedule","settings"].forEach((id) => {
      $("tab-" + id).classList.toggle("hidden", id !== tab);
    });
    if (tab === "messages") loadConversations();
    if (tab === "categories") loadCategoriesScreen();
    if (tab === "notifications") loadNotifications();
    if (tab === "ai") loadAiTopics();
    if (tab === "bulk") loadBulkScreen();
    if (tab === "schedule") loadScheduleAndWatches();
    if (tab === "settings") loadSettings();
  }

  async function refreshAll() {
    await Promise.allSettled([loadStatus(), loadConversations(), loadQuickReplies(), loadCategoriesCache()]);
  }

  async function loadStatus() {
    try {
      const d = await api("/api/status");
      const tel = d.telemetry || {};
      const ram = Math.round(tel.ramUsedPercent || 0);
      const cpu = Math.round(tel.cpuUsagePercent || 0);
      const tmp = (tel.temperatureCelsius || 0).toFixed(1);
      $("telemetryPill").textContent = "RAM " + ram + "% • CPU " + cpu + "% • " + tmp + "°C";
      $("offloadModelBtn").classList.toggle("hidden", !d.isLocalModelLoaded);
    } catch {}
  }

  async function pollLiveEvents() {
    if (!authToken) return;
    try {
      const q = "?lastSmsId=" + encodeURIComponent(lastSmsId) + "&lastNotifId=" + encodeURIComponent(lastNotifId);
      const d = await api("/api/events" + q);
      if (d.maxSmsId > lastSmsId) lastSmsId = d.maxSmsId;
      if (d.maxNotifId > lastNotifId) lastNotifId = d.maxNotifId;
      if (!eventsInitialized) {
        eventsInitialized = true;
        return;
      }
      const smsList = d.newSms || [];
      const notifList = d.newNotifications || [];
      if (smsList.length) {
        smsList.forEach((m) => {
          showLiveAlert(
            "💬 " + t("liveNewSms") + ": " + (m.displayName || m.address),
            m.body,
            () => { switchTab("messages"); openThread(m.threadId); },
            false
          );
        });
        if (activeTab === "messages") loadConversations();
        if (currentThread && smsList.some((m) => m.threadId === currentThread.threadId)) {
          openThread(currentThread.threadId);
        }
      }
      if (notifList.length) {
        notifList.forEach((n) => {
          showLiveAlert(
            "🔔 " + (n.appName || t("liveNewNotif")) + (n.senderOrTitle ? " • " + n.senderOrTitle : ""),
            n.body,
            () => { switchTab("notifications"); loadNotifications(); },
            true
          );
        });
      }
    } catch {}
  }

  async function loadQuickReplies() {
    try {
      const d = await api("/api/settings");
      quickReplies = Array.isArray(d.quickReplies) ? d.quickReplies : [];
      const bar = $("quickReplyBar"); bar.innerHTML = "";
      quickReplies.forEach((qr) => {
        const b = el("button", "chip bidi", qr);
        b.onclick = () => {
          $("smsDraft").value = qr;
          $("draftCharCount").textContent = String(qr.length);
          autoGrowTextarea($("smsDraft"));
          $("smsDraft").focus();
        };
        bar.appendChild(b);
      });
    } catch {}
  }

  async function loadCategoriesCache() {
    try {
      const d = await api("/api/categories");
      categoriesCache = d.categories || [];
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
      const titleWrap = el("div", "title bidi");
      if (c.isPinned) titleWrap.appendChild(document.createTextNode("📌 "));
      if (c.isMuted) titleWrap.appendChild(document.createTextNode("🔇 "));
      if (c.isReplyWatchActive) titleWrap.appendChild(document.createTextNode("🔔 "));
      titleWrap.appendChild(looksLikePhone(c.displayName) ? phoneEl(c.displayName) : document.createTextNode(c.displayName));
      top.appendChild(titleWrap);
      top.appendChild(el("div", "meta", fmtTime(c.timestamp)));
      card.appendChild(top);
      const bot = el("div", "card-row");
      const sn = el("div", "snippet", c.body || "");
      sn.dir = "auto";
      bot.appendChild(sn);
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
    const tEl = $("threadTitle"); tEl.innerHTML = "";
    const disp = data.displayName || data.address || ("#" + threadId);
    tEl.appendChild(looksLikePhone(disp) ? phoneEl(disp) : document.createTextNode(disp));
    const subEl = $("threadSub"); subEl.innerHTML = "";
    if (data.address) subEl.appendChild(phoneEl(data.address));
    const dial = sanitizeDial(data.address || "");
    const callLink = $("threadCallLink");
    if (dial.length >= 3) {
      callLink.href = "tel:" + dial;
      callLink.classList.remove("hidden");
    } else {
      callLink.classList.add("hidden");
    }
    $("threadCopyPhoneBtn").classList.toggle("hidden", !data.address);
    $("threadAskAiBtn").classList.remove("hidden");
    const wb = $("threadWatchBtn");
    wb.textContent = data.isReplyWatchActive ? t("watching") : t("watch");
    wb.classList.toggle("active", !!data.isReplyWatchActive);
    const mb = $("threadMuteBtn");
    mb.textContent = data.isMuted ? "🔇 " + t("muted") : "🔔 " + t("mute");
    mb.classList.toggle("active", !!data.isMuted);

    const list = $("msgList"); list.innerHTML = "";
    const msgs = data.messages || [];
    if (!msgs.length) list.appendChild(el("div", "empty", t("noData")));
    msgs.forEach((m) => {
      const b = el("div", "bubble " + (m.isOutgoing ? "out" : "in"));
      if (m.categoryName) {
        const badge = el("span", "badge " + (m.isAiAssigned ? "soft" : "ok"), (m.isAiAssigned ? "✨ " : "🏷 ") + m.categoryName);
        badge.style.alignSelf = "flex-start";
        badge.style.cursor = "pointer";
        badge.onclick = () => openAssignCategoryModal(m.id, m.categoryId);
        b.appendChild(badge);
      }
      const txt = el("div", "bubble-text");
      txt.dir = "auto";
      appendLinkifiedText(txt, m.body);
      b.appendChild(txt);
      const foot = el("div", "bubble-actions");
      foot.appendChild(el("span", null, (m.isPinned ? "📌 " : "") + fmtTime(m.timestamp)));
      const acts = el("span");
      const ct = el("button", null, "🏷 " + t("catAssign"));
      ct.onclick = () => openAssignCategoryModal(m.id, m.categoryId);
      const cp = el("button", null, t("copy"));
      cp.onclick = () => navigator.clipboard?.writeText(m.body).then(() => toast(t("copied")));
      const fw = el("button", null, t("fwd"));
      fw.onclick = () => openForwardModal(m.body);
      const pn = el("button", null, m.isPinned ? t("unpin") : t("pin"));
      pn.onclick = async () => { await api("/api/messages/" + m.id + "/pin", { method:"POST", body:JSON.stringify({ pinned: !m.isPinned }) }); openThread(threadId); };
      const dl = el("button", null, t("del"));
      dl.onclick = async () => { if (!confirm(t("confirmDel"))) return; await api("/api/messages/" + m.id, { method:"DELETE" }); openThread(threadId); };
      [ct,cp,fw,pn,dl].forEach((x) => acts.appendChild(x));
      foot.appendChild(acts);
      b.appendChild(foot);
      list.appendChild(b);
    });
    list.scrollTop = list.scrollHeight;
    await api("/api/threads/" + threadId + "/read", { method:"POST" }).catch(()=>{});
    loadConversations();
  }

  function openAssignCategoryModal(smsId, currentCatId) {
    showModal(t("catAssign"), async (box, close) => {
      await loadCategoriesCache();
      const chips = el("div", "chip-row");
      categoriesCache.forEach((c) => {
        const btn = el("button", "chip" + (c.id === currentCatId ? " active" : ""), c.name + " (" + c.messageCount + ")");
        btn.onclick = async () => {
          await api("/api/messages/" + smsId + "/category", { method:"POST", body:JSON.stringify({ categoryId: c.id }) });
          toast(t("sent")); close();
          if (currentThread) openThread(currentThread.threadId);
          if (activeTab === "categories") loadCategoriesScreen();
        };
        chips.appendChild(btn);
      });
      box.appendChild(chips);
      const newInp = el("input"); newInp.dir = "auto"; newInp.placeholder = t("catNew") + "...";
      const row = el("div", "card-row");
      if (currentCatId > 0) {
        const rm = el("button", "danger", t("catRemove"));
        rm.onclick = async () => {
          await api("/api/messages/" + smsId + "/category", { method:"POST", body:JSON.stringify({ remove: true }) });
          toast(t("sent")); close();
          if (currentThread) openThread(currentThread.threadId);
          if (activeTab === "categories") loadCategoriesScreen();
        };
        row.appendChild(rm);
      }
      const add = el("button", "primary", t("ok"));
      add.onclick = async () => {
        const name = newInp.value.trim(); if (!name) return;
        await api("/api/messages/" + smsId + "/category", { method:"POST", body:JSON.stringify({ categoryName: name }) });
        toast(t("sent")); close();
        if (currentThread) openThread(currentThread.threadId);
        if (activeTab === "categories") loadCategoriesScreen();
      };
      const cancel = el("button", "ghost", t("cancel")); cancel.onclick = close;
      row.appendChild(cancel); row.appendChild(add);
      box.appendChild(newInp); box.appendChild(row);
    });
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
      const addr = el("input"); addr.dir = "ltr"; addr.placeholder = t("recipient");
      const body = el("textarea"); body.dir = "auto"; body.rows = 4; body.placeholder = t("body"); body.value = prefillBody;
      const list = el("div"); list.style.maxHeight = "160px"; list.style.overflowY = "auto"; list.style.display = "flex"; list.style.flexDirection = "column"; list.style.gap = "4px";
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
        const b = el("button", "ghost bidi");
        b.style.textAlign = "start";
        b.appendChild(document.createTextNode(c.displayName + " ("));
        b.appendChild(phoneEl(c.phoneNumber));
        b.appendChild(document.createTextNode(")"));
        b.onclick = () => { addr.value = c.phoneNumber; };
        list.appendChild(b);
      });
    });
  }
  const openForwardModal = (body) => openNewSmsModal(body);

  function openScheduleModal(defaultAddr = "", defaultThreadId = 0) {
    showModal(t("schedule"), (box, close) => {
      const addr = el("input"); addr.dir = "ltr"; addr.placeholder = t("recipient"); addr.value = defaultAddr;
      const body = el("textarea"); body.dir = "auto"; body.rows = 4; body.placeholder = t("body");
      const dt = el("input"); dt.type = "datetime-local"; dt.dir = "ltr";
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

  // Categories Tab
  async function loadCategoriesScreen() {
    const area = $("categoriesArea");
    const [catsData, msgsData, scanSt] = await Promise.all([
      api("/api/categories"),
      api("/api/categories/messages" + (selectedCategoryId > 0 ? "?categoryId=" + selectedCategoryId : "")),
      api("/api/categories/scan/status")
    ]);
    categoriesCache = catsData.categories || [];
    const msgs = msgsData.messages || [];
    area.innerHTML = "";

    // Batch Scan Card
    const scanCard = el("div", "setting-card");
    scanCard.appendChild(el("div", "title", t("catScanTitle")));
    const scanRow = el("div", "chip-row");
    const rangeSel = el("select");
    [["7",t("range7")],["30",t("range30")],["90",t("range90")],["0",t("rangeAll")]].forEach(([v,lbl]) => {
      const o = el("option", null, lbl); o.value = v; rangeSel.appendChild(o);
    });
    rangeSel.value = "30";
    const reclLabel = el("label");
    reclLabel.style.display = "flex"; reclLabel.style.alignItems = "center"; reclLabel.style.gap = "6px"; reclLabel.style.fontSize = ".84rem";
    const reclCb = el("input"); reclCb.type = "checkbox";
    reclLabel.appendChild(reclCb); reclLabel.appendChild(document.createTextNode(t("catReclassify")));
    const scanBtn = el("button", scanSt.isRunning ? "danger" : "primary", scanSt.isRunning ? t("catStopBtn") : t("catScanBtn"));
    scanBtn.onclick = async () => {
      if (scanSt.isRunning) {
        await api("/api/categories/scan/stop", { method:"POST" });
      } else {
        const days = Number(rangeSel.value) || 0;
        const now = Date.now();
        const startMs = days > 0 ? now - days * 86400000 : 0;
        await api("/api/categories/scan", { method:"POST", body:JSON.stringify({ startMs, endMs: now, reclassifyExisting: reclCb.checked }) });
      }
      startScanPolling();
      loadCategoriesScreen();
    };
    scanRow.appendChild(rangeSel); scanRow.appendChild(reclLabel); scanRow.appendChild(scanBtn);
    scanCard.appendChild(scanRow);

    if (scanSt.isRunning || scanSt.totalCount > 0 || scanSt.lastMessage) {
      const bar = el("div", "progress-bar");
      const fill = el("div"); fill.style.width = Math.round((scanSt.progress || 0) * 100) + "%";
      bar.appendChild(fill);
      scanCard.appendChild(bar);
      const info = scanSt.isRunning
        ? (scanSt.processedCount + " / " + scanSt.totalCount + " (✓ " + scanSt.assignedCount + ", • " + scanSt.skippedCount + ", ! " + scanSt.errorCount + ")")
        : (scanSt.lastMessage || "");
      if (info) scanCard.appendChild(el("div", "meta", info));
    }
    if (scanSt.isRunning) startScanPolling();
    else if (scanPollTimer) { clearInterval(scanPollTimer); scanPollTimer = null; }
    area.appendChild(scanCard);

    // Filter chips & Create category button
    const chipBar = el("div", "chip-row");
    const allChip = el("button", "chip" + (selectedCategoryId === 0 ? " active" : ""), t("catAll"));
    allChip.onclick = () => { selectedCategoryId = 0; loadCategoriesScreen(); };
    chipBar.appendChild(allChip);
    categoriesCache.forEach((c) => {
      const btn = el("button", "chip" + (selectedCategoryId === c.id ? " active" : ""), (c.isAiCreated ? "✨ " : "") + c.name + " (" + c.messageCount + ")");
      btn.onclick = () => { selectedCategoryId = c.id; loadCategoriesScreen(); };
      chipBar.appendChild(btn);
    });
    const addBtn = el("button", "primary", "+ " + t("catNew"));
    addBtn.onclick = () => openCategoryFormModal(null);
    chipBar.appendChild(addBtn);
    if (selectedCategoryId > 0) {
      const cur = categoriesCache.find((c) => c.id === selectedCategoryId);
      if (cur) {
        const rn = el("button", "ghost", t("catRename"));
        rn.onclick = () => openCategoryFormModal(cur);
        const dl = el("button", "danger", t("del"));
        dl.onclick = async () => {
          if (!confirm(t("confirmDel"))) return;
          await api("/api/categories/" + cur.id, { method:"DELETE" });
          selectedCategoryId = 0; loadCategoriesScreen();
        };
        chipBar.appendChild(rn); chipBar.appendChild(dl);
      }
    }
    area.appendChild(chipBar);

    if (!msgs.length) {
      area.appendChild(el("div", "empty", t("noData")));
      return;
    }
    msgs.forEach((m) => {
      const c = el("div", "card");
      const top = el("div", "card-row");
      const who = el("div", "title bidi");
      who.appendChild(looksLikePhone(m.displayName) ? phoneEl(m.displayName) : document.createTextNode(m.displayName));
      top.appendChild(who);
      const right = el("span", "chip-row");
      right.appendChild(el("span", "badge " + (m.isAiAssigned ? "soft" : "ok"), (m.isAiAssigned ? t("catAi") + ": " : "") + m.categoryName));
      right.appendChild(el("span", "meta", fmtTime(m.timestamp)));
      top.appendChild(right);
      c.appendChild(top);
      const bodyEl = el("div", "bubble-text"); bodyEl.dir = "auto";
      appendLinkifiedText(bodyEl, m.body);
      c.appendChild(bodyEl);
      if (m.reason) c.appendChild(el("div", "meta bidi", m.reason));
      const acts = el("div", "bubble-actions");
      acts.appendChild(el("span"));
      const btns = el("span");
      const rm = el("button", "danger", t("catRemove"));
      rm.onclick = async (e) => {
        e.stopPropagation();
        await api("/api/messages/" + m.smsId + "/category", { method:"POST", body:JSON.stringify({ remove: true }) });
        loadCategoriesScreen();
      };
      btns.appendChild(rm);
      acts.appendChild(btns);
      c.appendChild(acts);
      c.onclick = () => { switchTab("messages"); openThread(m.threadId); };
      area.appendChild(c);
    });
  }

  function startScanPolling() {
    if (scanPollTimer) return;
    scanPollTimer = setInterval(async () => {
      if (!authToken || activeTab !== "categories") { clearInterval(scanPollTimer); scanPollTimer = null; return; }
      loadCategoriesScreen();
    }, 2000);
  }

  function openCategoryFormModal(existing) {
    showModal(existing ? t("catRename") : t("catNew"), (box, close) => {
      const name = el("input"); name.dir = "auto"; name.placeholder = t("catName"); name.value = existing ? existing.name : "";
      const desc = el("textarea"); desc.dir = "auto"; desc.rows = 2; desc.placeholder = t("catDesc"); desc.value = existing ? (existing.description || "") : "";
      const row = el("div", "card-row");
      const cancel = el("button", "ghost", t("cancel")); cancel.onclick = close;
      const ok = el("button", "primary", t("save"));
      ok.onclick = async () => {
        if (!name.value.trim()) return;
        if (existing) {
          await api("/api/categories/" + existing.id, { method:"PUT", body:JSON.stringify({ name: name.value.trim(), description: desc.value.trim() }) });
        } else {
          await api("/api/categories", { method:"POST", body:JSON.stringify({ name: name.value.trim(), description: desc.value.trim() }) });
        }
        toast(t("sent")); close(); loadCategoriesScreen();
      };
      row.appendChild(cancel); row.appendChild(ok);
      box.appendChild(name); box.appendChild(desc); box.appendChild(row);
    });
  }

  // Search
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
      const tWrap = el("div", "title bidi", "[" + r.source + "] ");
      tWrap.appendChild(looksLikePhone(r.senderDisplayName) ? phoneEl(r.senderDisplayName) : document.createTextNode(r.senderDisplayName));
      top.appendChild(tWrap);
      top.appendChild(el("div", "meta", fmtTime(r.timestamp)));
      c.appendChild(top);
      const sn = el("div", "snippet"); sn.dir = "auto"; appendLinkifiedText(sn, r.body); c.appendChild(sn);
      if (r.source === "SMS" && r.threadId > 0) {
        c.onclick = () => { switchTab("messages"); openThread(r.threadId); };
      }
      box.appendChild(c);
    });
  }

  // Notifications with extracted URL chips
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
      top.appendChild(el("div", "title bidi", (n.appName || "") + (n.senderOrTitle ? " • " + n.senderOrTitle : "")));
      const right = el("span"); right.style.display = "flex"; right.style.gap = "6px"; right.style.alignItems = "center";
      if (!n.isRead) right.appendChild(el("span", "badge", "●"));
      right.appendChild(el("span", "meta", fmtTime(n.timestamp)));
      top.appendChild(right);
      c.appendChild(top);
      const b = el("div", "bubble-text"); b.dir = "auto"; appendLinkifiedText(b, n.body); c.appendChild(b);

      // Render extracted clickable URL chips
      const rawUrls = Array.isArray(n.urls) && n.urls.length
        ? n.urls
        : String(n.extractedUrls || "").split(/[\n,]+/).map((s) => s.trim()).filter(Boolean);
      const uniqueUrls = [...new Set(rawUrls.map(safeUrl).filter(Boolean))];
      if (uniqueUrls.length) {
        const linkRow = el("div", "link-row");
        uniqueUrls.forEach((u) => {
          const a = el("a", "link-chip", "🔗 " + u.replace(/^https?:\/\//i, "").slice(0, 48));
          a.href = u; a.target = "_blank"; a.rel = "noopener noreferrer"; a.dir = "ltr";
          linkRow.appendChild(a);
        });
        c.appendChild(linkRow);
      }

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

  // Thread AI Drawer
  function openThreadAiDrawer() {
    if (!currentThread) return;
    $("threadAiSub").textContent = currentThread.displayName || currentThread.address || ("#" + currentThread.threadId);
    $("threadAiDrawerBg").classList.remove("hidden");
    $("threadAiDraft").focus();
  }
  async function sendThreadAiAsk() {
    if (!currentThread) return;
    const q = $("threadAiDraft").value.trim(); if (!q) return;
    $("threadAiDraft").value = "";
    $("threadAiStopBtn").classList.remove("hidden");
    const list = $("threadAiMsgList");
    const userB = el("div", "bubble out");
    const ut = el("div", "bubble-text", q); ut.dir = "auto"; userB.appendChild(ut);
    list.appendChild(userB); list.scrollTop = list.scrollHeight;
    try {
      const r = await api("/api/ai/ask", {
        method:"POST",
        body:JSON.stringify({ topicId: threadAiTopicId, threadId: currentThread.threadId, question: q, includeNotifications: false })
      });
      threadAiTopicId = r.topicId || threadAiTopicId;
      const ab = el("div", "bubble in");
      const at = el("div", "bubble-text"); at.dir = "auto"; appendLinkifiedText(at, r.answer || r.summary || "");
      ab.appendChild(at); list.appendChild(ab); list.scrollTop = list.scrollHeight;
    } catch (e) {
      const eb = el("div", "bubble in");
      eb.appendChild(el("div", "bubble-text", "Error: " + e.message));
      list.appendChild(eb);
    } finally {
      $("threadAiStopBtn").classList.add("hidden");
    }
  }

  // General AI Tab
  async function loadAiTopics() {
    const d = await api("/api/ai/topics");
    const list = $("aiTopicsList"); list.innerHTML = "";
    (d.topics || []).forEach((tp) => {
      const c = el("div", "card" + (activeTopicId === tp.id ? " selected" : ""));
      const row = el("div", "card-row");
      row.appendChild(el("div", "title bidi", tp.title));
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
      const txt = el("div", "bubble-text"); txt.dir = "auto"; appendLinkifiedText(txt, m.text);
      b.appendChild(txt);
      list.appendChild(b);
    });
    list.scrollTop = list.scrollHeight;
  }
  async function sendAiAsk() {
    const q = $("aiDraft").value.trim(); if (!q) return;
    $("aiDraft").value = "";
    $("aiStopBtn").classList.remove("hidden");
    const list = $("aiMsgList");
    const userB = el("div", "bubble out");
    const ut = el("div", "bubble-text", q); ut.dir = "auto"; userB.appendChild(ut);
    list.appendChild(userB); list.scrollTop = list.scrollHeight;
    try {
      const r = await api("/api/ai/ask", { method:"POST", body:JSON.stringify({ topicId: activeTopicId, question: q }) });
      activeTopicId = r.topicId || activeTopicId;
      await loadAiTopics();
      await loadAiTopicMessages(activeTopicId);
    } catch (e) {
      const errB = el("div", "bubble in");
      errB.appendChild(el("div", "bubble-text", "Error: " + e.message));
      list.appendChild(errB);
    } finally {
      $("aiStopBtn").classList.add("hidden");
    }
  }

  // Scheduled & Reply Watches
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
      const title = el("div", "title bidi");
      title.appendChild(looksLikePhone(w.displayName) ? phoneEl(w.displayName) : document.createTextNode(w.displayName));
      title.appendChild(document.createTextNode(" ("));
      title.appendChild(phoneEl(w.address));
      title.appendChild(document.createTextNode(")"));
      r.appendChild(title);
      const stop = el("button", "danger", t("stop"));
      stop.onclick = async () => { await api("/api/reply-watches/" + w.threadId, { method:"DELETE" }); loadScheduleAndWatches(); };
      r.appendChild(stop);
      c.appendChild(r);
      if (w.hasReceivedReply) c.appendChild(el("div", "badge danger bidi", w.lastReplyBody || "Unread reply!"));
      area.appendChild(c);
    });

    area.appendChild(el("h3", null, t("schedule") + " (" + (sch.items || []).length + ")"));
    (sch.items || []).forEach((it) => {
      const c = el("div", "card");
      const r = el("div", "card-row");
      const tEl = el("div", "title bidi");
      tEl.appendChild(looksLikePhone(it.displayName) ? phoneEl(it.displayName) : document.createTextNode(it.displayName));
      tEl.appendChild(document.createTextNode(" — " + it.status));
      r.appendChild(tEl);
      r.appendChild(el("div", "meta", fmtTime(it.scheduledAtMs)));
      c.appendChild(r);
      const sn = el("div", "snippet", it.body); sn.dir = "auto"; c.appendChild(sn);
      const acts = el("div", "bubble-actions");
      const btns = el("span");
      if (it.status === "PENDING") {
        const sBtn = el("button", "primary", t("sendNow"));
        sBtn.onclick = async () => { await api("/api/scheduled/" + it.id + "/send-now", { method:"POST" }); loadScheduleAndWatches(); };
        btns.appendChild(sBtn);
      }
      const dl = el("button", "danger", t("del"));
      dl.onclick = async () => { await api("/api/scheduled/" + it.id, { method:"DELETE" }); loadScheduleAndWatches(); };
      btns.appendChild(dl);
      acts.appendChild(btns);
      c.appendChild(acts);
      area.appendChild(c);
    });
  }

  // Full Settings Editor
  function mkToggle(label, checked) {
    const row = el("label", "setting-row");
    row.appendChild(el("span", null, label));
    const cb = el("input"); cb.type = "checkbox"; cb.checked = !!checked;
    row.appendChild(cb);
    return { row, cb };
  }
  function mkField(label, inputEl) {
    const wrap = el("label", "field");
    wrap.appendChild(el("span", null, label));
    wrap.appendChild(inputEl);
    return wrap;
  }
  function mkSelect(options, value) {
    const s = el("select");
    options.forEach(([v,l]) => { const o = el("option", null, l); o.value = v; s.appendChild(o); });
    s.value = value;
    return s;
  }

  async function loadSettings() {
    const [s, st] = await Promise.all([api("/api/settings"), api("/api/status")]);
    const area = $("settingsArea"); area.innerHTML = "";
    const grid = el("div", "grid");

    // 1. General & Appearance
    const gen = el("div", "setting-card");
    gen.appendChild(el("div", "title", t("secGeneral")));
    const langSel = mkSelect([["SYSTEM","System"],["PERSIAN","فارسی"],["ENGLISH","English"]], s.language);
    const calSel = mkSelect([["AUTO","Auto"],["PERSIAN_JALALI","Jalali / شمسی"],["GREGORIAN","Gregorian / میلادی"]], s.calendarPreference);
    const themeSel = mkSelect([["SYSTEM","System"],["LIGHT","Light"],["DARK","Dark"]], s.themeMode);
    const sortSel = mkSelect([["UNREAD_FIRST",t("sortUnread")],["NEWEST_FIRST",t("sortNewest")],["OLDEST_FIRST",t("sortOldest")],["NAME_ASC",t("sortName")]], s.smsSortOrder);
    const dynTog = mkToggle("Dynamic Color", s.dynamicColor);
    const saveGen = el("button", "primary", t("save"));
    saveGen.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        language: langSel.value, calendarPreference: calSel.value, themeMode: themeSel.value,
        smsSortOrder: sortSel.value, dynamicColor: dynTog.cb.checked
      })});
      isFa = langSel.value === "PERSIAN" || (langSel.value === "SYSTEM" && isFa);
      if (themeSel.value === "DARK") { theme = "dark"; document.documentElement.setAttribute("data-theme", "dark"); }
      else if (themeSel.value === "LIGHT") { theme = "light"; document.documentElement.setAttribute("data-theme", "light"); }
      applyLangAndLabels(); toast(t("sent"));
    };
    gen.appendChild(mkField("Language / زبان", langSel));
    gen.appendChild(mkField("Calendar / تقویم", calSel));
    gen.appendChild(mkField("Theme / پوسته", themeSel));
    gen.appendChild(mkField("SMS Sort / مرتب‌سازی", sortSel));
    gen.appendChild(dynTog.row);
    gen.appendChild(saveGen);
    grid.appendChild(gen);

    // 2. Notifications & Filters
    const notif = el("div", "setting-card");
    notif.appendChild(el("div", "title", t("secNotif")));
    const capTog = mkToggle("Capture Notifications / ذخیره اعلان‌ها", s.captureNotifications);
    const smsNTog = mkToggle("SMS Notifications / اعلان پیامک", s.smsNotificationsEnabled);
    const prevTog = mkToggle("Show Preview Text / نمایش متن پیام", s.showNotificationPreviewText);
    const vibTog = mkToggle("Vibrate / لرزش", s.notificationVibrate);
    const otpTog = mkToggle("Auto-copy OTP / کپی خودکار کد", s.autoCopyOtp);
    const pkgArea = el("textarea"); pkgArea.rows = 2; pkgArea.dir = "ltr"; pkgArea.value = (s.blockedNotificationPackages || []).join("\n");
    const kwArea = el("textarea"); kwArea.rows = 2; kwArea.dir = "auto"; kwArea.value = (s.blockedNotificationKeywords || []).join("\n");
    const saveNotif = el("button", "primary", t("save"));
    saveNotif.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        captureNotifications: capTog.cb.checked,
        smsNotificationsEnabled: smsNTog.cb.checked,
        showNotificationPreviewText: prevTog.cb.checked,
        notificationVibrate: vibTog.cb.checked,
        autoCopyOtp: otpTog.cb.checked,
        blockedNotificationPackages: pkgArea.value.split("\n").map((x)=>x.trim()).filter(Boolean),
        blockedNotificationKeywords: kwArea.value.split("\n").map((x)=>x.trim()).filter(Boolean)
      })});
      toast(t("sent"));
    };
    notif.appendChild(capTog.row); notif.appendChild(smsNTog.row); notif.appendChild(prevTog.row);
    notif.appendChild(vibTog.row); notif.appendChild(otpTog.row);
    notif.appendChild(mkField("Blocked Packages (1/line)", pkgArea));
    notif.appendChild(mkField("Blocked Keywords (1/line)", kwArea));
    notif.appendChild(saveNotif);
    grid.appendChild(notif);

    // 3. Reply Watch
    const rwCard = el("div", "setting-card");
    rwCard.appendChild(el("div", "title", t("secWatch")));
    const rwInt = el("input"); rwInt.type = "number"; rwInt.min = "1"; rwInt.max = "1440"; rwInt.dir = "ltr";
    rwInt.value = String(s.replyWatchIntervalMinutes || 5);
    const rwVib = mkToggle("Vibrate / لرزش", s.replyWatchVibrate);
    const saveRw = el("button", "primary", t("save"));
    saveRw.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        replyWatchIntervalMinutes: Math.max(1, Number(rwInt.value) || 5),
        replyWatchVibrate: rwVib.cb.checked
      })});
      toast(t("sent"));
    };
    rwCard.appendChild(mkField("Interval (minutes)", rwInt));
    rwCard.appendChild(rwVib.row);
    rwCard.appendChild(saveRw);
    grid.appendChild(rwCard);

    // 3.1 Muted SMS Senders
    const mutedCard = el("div", "setting-card");
    mutedCard.appendChild(el("div", "title", t("secMuted")));
    const mutedListHost = el("div");
    mutedListHost.style.display = "flex";
    mutedListHost.style.flexDirection = "column";
    mutedListHost.style.gap = "6px";
    mutedListHost.appendChild(el("div", "meta", "..."));
    mutedCard.appendChild(mutedListHost);
    grid.appendChild(mutedCard);
    api("/api/muted-senders").then((md) => {
      mutedListHost.innerHTML = "";
      const items = md.mutedSenders || [];
      if (!items.length) {
        mutedListHost.appendChild(el("div", "meta", t("noMuted")));
        return;
      }
      items.forEach((item) => {
        const row = el("div", "setting-row");
        const left = el("div");
        left.style.minWidth = "0";
        const nm = el("div", "bidi");
        nm.style.fontWeight = "600";
        nm.appendChild(document.createTextNode("🔇 "));
        nm.appendChild(looksLikePhone(item.displayName) ? phoneEl(item.displayName) : document.createTextNode(item.displayName || item.address));
        left.appendChild(nm);
        if (item.address && item.address !== item.displayName) {
          const ad = el("div", "meta");
          ad.appendChild(phoneEl(item.address));
          left.appendChild(ad);
        }
        const unm = el("button", "ghost", t("unmute"));
        unm.onclick = async () => {
          if (item.threadId > 0) {
            await api("/api/muted-senders/" + item.threadId, { method: "DELETE" });
          } else {
            await api("/api/muted-senders/toggle", { method: "POST", body: JSON.stringify({ threadId: item.threadId, address: item.address, displayName: item.displayName }) });
          }
          toast(t("sent"));
          loadSettings();
          if (activeTab === "messages") loadConversations();
        };
        row.appendChild(left);
        row.appendChild(unm);
        mutedListHost.appendChild(row);
      });
    }).catch(() => {
      mutedListHost.innerHTML = "";
      mutedListHost.appendChild(el("div", "meta", t("noMuted")));
    });

    // 3.2 Auto-Retry Undelivered SMS
    const retryCard = el("div", "setting-card");
    retryCard.appendChild(el("div", "title", t("secAutoRetry")));
    const retryTog = mkToggle(t("retryEnable"), !!s.smsAutoRetryEnabled);
    const retryInt = el("input"); retryInt.type = "number"; retryInt.min = "5"; retryInt.max = "86400"; retryInt.dir = "ltr";
    retryInt.value = String(s.smsRetryIntervalSeconds || 60);
    const retryMax = el("input"); retryMax.type = "number"; retryMax.min = "0"; retryMax.max = "10"; retryMax.dir = "ltr";
    retryMax.value = String(s.smsMaxRetries != null ? s.smsMaxRetries : 2);
    const saveRetry = el("button", "primary", t("save"));
    saveRetry.onclick = async () => {
      const enabled = retryTog.cb.checked;
      const intervalSec = Math.max(5, Math.min(86400, Number(retryInt.value) || 60));
      const maxR = Math.max(0, Math.min(10, Number(retryMax.value) || 0));
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        smsAutoRetryEnabled: enabled,
        smsRetryIntervalSeconds: intervalSec,
        smsMaxRetries: maxR
      })});
      bulkRetryEnabled = enabled;
      bulkRetryIntervalSec = intervalSec;
      bulkRetryMax = maxR;
      toast(t("sent"));
    };
    retryCard.appendChild(retryTog.row);
    retryCard.appendChild(mkField(t("retryIntervalSec"), retryInt));
    retryCard.appendChild(mkField(t("retryMaxCount"), retryMax));
    retryCard.appendChild(saveRetry);
    grid.appendChild(retryCard);

    // 4. Quick Replies
    const qrCard = el("div", "setting-card");
    qrCard.appendChild(el("div", "title", t("secQuick")));
    const qrArea = el("textarea"); qrArea.rows = 5; qrArea.dir = "auto";
    qrArea.value = (s.quickReplies || []).join("\n");
    const qrBtns = el("div", "card-row");
    const qrReset = el("button", "ghost", t("reset"));
    qrReset.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({ resetQuickReplies: true }) });
      await loadQuickReplies(); loadSettings(); toast(t("sent"));
    };
    const qrSave = el("button", "primary", t("save"));
    qrSave.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        quickReplies: qrArea.value.split("\n").map((x)=>x.trim()).filter(Boolean)
      })});
      await loadQuickReplies(); toast(t("sent"));
    };
    qrBtns.appendChild(qrReset); qrBtns.appendChild(qrSave);
    qrCard.appendChild(mkField("Templates (1 per line)", qrArea));
    qrCard.appendChild(qrBtns);
    grid.appendChild(qrCard);

    // 5. Cloud AI (write-only API key!)
    const cloudCard = el("div", "setting-card");
    cloudCard.appendChild(el("div", "title", t("secCloudAi")));
    cloudCard.appendChild(el("span", "badge " + (s.aiApiKeyConfigured ? "ok" : "warn"), s.aiApiKeyConfigured ? t("apiKeySet") : t("apiKeyMissing")));
    const provSel = mkSelect([["OPENAI_COMPATIBLE","OpenAI Compatible"],["GEMINI_REST","Gemini REST"],["CUSTOM","Custom"]], s.aiProviderType);
    const baseInp = el("input"); baseInp.dir = "ltr"; baseInp.value = s.aiBaseUrl || "";
    const modelInp = el("input"); modelInp.dir = "ltr"; modelInp.value = s.aiModelName || "";
    const keyInp = el("input"); keyInp.type = "password"; keyInp.dir = "ltr"; keyInp.autocomplete = "off";
    keyInp.placeholder = s.aiApiKeyConfigured ? "•••••••• (unchanged)" : "API Key";
    const ctxInp = el("input"); ctxInp.type = "number"; ctxInp.dir = "ltr"; ctxInp.min = "1024"; ctxInp.value = String(s.aiContextLimitTokens || 32000);
    const maxOutInp = el("input"); maxOutInp.type = "number"; maxOutInp.dir = "ltr"; maxOutInp.min = "256"; maxOutInp.value = String(s.aiMaxOutputTokens || 4096);
    const cloudBtns = el("div", "card-row");
    const clrKey = el("button", "danger", t("clearKey"));
    clrKey.onclick = async () => {
      if (!confirm(t("confirmDel"))) return;
      await api("/api/settings", { method:"POST", body:JSON.stringify({ clearAiApiKey: true }) });
      loadSettings(); toast(t("sent"));
    };
    const saveCloud = el("button", "primary", t("save"));
    saveCloud.onclick = async () => {
      const payload = {
        aiProviderType: provSel.value, aiBaseUrl: baseInp.value.trim(), aiModelName: modelInp.value.trim(),
        aiContextLimitTokens: Number(ctxInp.value) || 32000, aiMaxOutputTokens: Number(maxOutInp.value) || 4096
      };
      if (keyInp.value.trim()) payload.aiApiKey = keyInp.value.trim();
      await api("/api/settings", { method:"POST", body:JSON.stringify(payload) });
      loadSettings(); toast(t("sent"));
    };
    cloudBtns.appendChild(clrKey); cloudBtns.appendChild(saveCloud);
    cloudCard.appendChild(mkField("Provider", provSel));
    cloudCard.appendChild(mkField("Base URL", baseInp));
    cloudCard.appendChild(mkField("Model", modelInp));
    cloudCard.appendChild(mkField("API Key (write-only)", keyInp));
    cloudCard.appendChild(mkField("Context Tokens", ctxInp));
    cloudCard.appendChild(mkField("Max Output Tokens", maxOutInp));
    cloudCard.appendChild(cloudBtns);
    grid.appendChild(cloudCard);

    // 6. Local AI
    const localCard = el("div", "setting-card");
    localCard.appendChild(el("div", "title", t("secLocalAi")));
    const modeSel = mkSelect([["CLOUD_WITH_LOCAL_FALLBACK","Cloud + Local Fallback"],["LOCAL_ONLY","Local Only"],["CLOUD_ONLY","Cloud Only"]], s.localAiMode);
    const offInp = el("input"); offInp.type = "number"; offInp.min = "0"; offInp.max = "120"; offInp.dir = "ltr"; offInp.value = String(s.localAiIdleOffloadMinutes);
    const modelOpts = (s.installedLocalModels || []).map((m) => [m.modelId, m.displayName]);
    if (!modelOpts.length) modelOpts.push(["", "—"]);
    const locModelSel = mkSelect(modelOpts, s.selectedLocalModelId || modelOpts[0][0]);
    const saveLocal = el("button", "primary", t("save"));
    saveLocal.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        localAiMode: modeSel.value,
        localAiIdleOffloadMinutes: Number(offInp.value) || 0,
        selectedLocalModelId: locModelSel.value
      })});
      toast(t("sent"));
    };
    localCard.appendChild(mkField("Mode", modeSel));
    localCard.appendChild(mkField("Idle Offload (minutes, 0 = off)", offInp));
    localCard.appendChild(mkField("Installed Model", locModelSel));
    localCard.appendChild(saveLocal);
    grid.appendChild(localCard);

    // 7. Topic Categorization
    const catCard = el("div", "setting-card");
    catCard.appendChild(el("div", "title", t("secTopicCat")));
    const catEn = mkToggle("Enable Auto-Categorization / فعال‌سازی", s.aiAutoCategorizeEnabled);
    const catInc = mkToggle("Categorize Incoming SMS / پیامک‌های جدید", s.aiAutoCategorizeOnIncoming);
    const catPrompt = el("textarea"); catPrompt.rows = 6; catPrompt.dir = "auto"; catPrompt.value = s.aiCategorizePrompt || "";
    const catBtns = el("div", "card-row");
    const catReset = el("button", "ghost", t("reset"));
    catReset.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({ resetAiCategorizePrompt: true }) });
      loadSettings(); toast(t("sent"));
    };
    const catSave = el("button", "primary", t("save"));
    catSave.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        aiAutoCategorizeEnabled: catEn.cb.checked,
        aiAutoCategorizeOnIncoming: catInc.cb.checked,
        aiCategorizePrompt: catPrompt.value
      })});
      toast(t("sent"));
    };
    catBtns.appendChild(catReset); catBtns.appendChild(catSave);
    catCard.appendChild(catEn.row); catCard.appendChild(catInc.row);
    catCard.appendChild(mkField("Prompt / پرامپت", catPrompt));
    catCard.appendChild(catBtns);
    grid.appendChild(catCard);

    // 8. Backup Settings
    const bkCard = el("div", "setting-card");
    bkCard.appendChild(el("div", "title", t("secBackup")));
    const bkSms = mkToggle("Include SMS / شامل پیامک‌ها", s.backupIncludeSms);
    const bkNotif = mkToggle("Include Alerts / شامل اعلان‌ها", s.backupIncludeNotifications);
    const bkMode = mkSelect([["MANUAL","Manual"],["WIFI_ONLY","Wi-Fi Only"],["DAILY","Daily"]], s.backupSyncMode);
    const saveBk = el("button", "primary", t("save"));
    saveBk.onclick = async () => {
      await api("/api/settings", { method:"POST", body:JSON.stringify({
        backupIncludeSms: bkSms.cb.checked,
        backupIncludeNotifications: bkNotif.cb.checked,
        backupSyncMode: bkMode.value
      })});
      toast(t("sent"));
    };
    bkCard.appendChild(bkSms.row); bkCard.appendChild(bkNotif.row);
    bkCard.appendChild(mkField("Sync Mode", bkMode));
    bkCard.appendChild(saveBk);
    grid.appendChild(bkCard);

    // 9. Read-only Status
    const statusCard = el("div", "setting-card");
    statusCard.appendChild(el("div", "title", t("secStatus")));
    statusCard.appendChild(el("div", "meta", "SMS Permissions: " + (st.hasSmsPermissions ? "ON" : "OFF")));
    statusCard.appendChild(el("div", "meta", "Default SMS App: " + (st.isDefaultSmsApp ? "ON" : "OFF")));
    statusCard.appendChild(el("div", "meta", "Notification Access: " + (st.isNotificationListenerEnabled ? "ON" : "OFF")));
    statusCard.appendChild(el("div", "meta", "Cloud AI Ready: " + (st.isCloudAiConfigured ? "YES" : "NO")));
    statusCard.appendChild(el("div", "meta", "Local AI: " + (st.activeLocalModelName || "—")));
    grid.appendChild(statusCard);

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
  $("browserAlertsBtn").onclick = async () => {
    if (!("Notification" in window)) { toast(t("browserAlertsOff")); return; }
    if (browserNotifsEnabled) {
      browserNotifsEnabled = false;
      $("browserAlertsBtn").classList.remove("active");
      toast(t("browserAlertsOff"));
      return;
    }
    const perm = Notification.permission === "granted" ? "granted" : await Notification.requestPermission();
    browserNotifsEnabled = (perm === "granted");
    $("browserAlertsBtn").classList.toggle("active", browserNotifsEnabled);
    toast(browserNotifsEnabled ? t("browserAlertsOn") : t("browserAlertsOff"));
  };
  document.querySelectorAll("#navBar button").forEach((b) => { b.onclick = () => switchTab(b.dataset.tab); });
  $("smsSortSelect").onchange = () => loadConversations();
  $("markAllSmsBtn").onclick = async () => { await api("/api/sms/read-all", { method:"POST" }); toast(t("sent")); loadConversations(); };
  $("newSmsBtn").onclick = () => openNewSmsModal();
  $("threadBackBtn").onclick = () => $("tab-messages").classList.remove("in-thread");
  $("threadHeaderInfo").onclick = () => {
    if (!currentThread || !currentThread.address) return;
    navigator.clipboard?.writeText(currentThread.address).then(() => toast(t("phoneCopied")));
  };
  $("threadCopyPhoneBtn").onclick = () => {
    if (!currentThread || !currentThread.address) return;
    navigator.clipboard?.writeText(currentThread.address).then(() => toast(t("phoneCopied")));
  };
  $("threadAskAiBtn").onclick = () => openThreadAiDrawer();
  $("threadAiCloseBtn").onclick = () => $("threadAiDrawerBg").classList.add("hidden");
  $("threadAiDrawerBg").onclick = (e) => { if (e.target === $("threadAiDrawerBg")) $("threadAiDrawerBg").classList.add("hidden"); };
  $("threadAiResetBtn").onclick = () => { threadAiTopicId = 0; $("threadAiMsgList").innerHTML = ""; $("threadAiDraft").focus(); };
  $("threadAiSendBtn").onclick = () => sendThreadAiAsk();
  $("threadAiStopBtn").onclick = async () => { await api("/api/ai/stop", { method:"POST" }); $("threadAiStopBtn").classList.add("hidden"); };
  $("threadWatchBtn").onclick = async () => {
    if (!currentThread) return;
    await api("/api/reply-watches/toggle", { method:"POST", body:JSON.stringify({ threadId: currentThread.threadId, address: currentThread.address, displayName: currentThread.displayName }) });
    openThread(currentThread.threadId);
  };
  $("threadMuteBtn").onclick = async () => {
    if (!currentThread) return;
    await api("/api/muted-senders/toggle", { method:"POST", body:JSON.stringify({ threadId: currentThread.threadId, address: currentThread.address, displayName: currentThread.displayName }) });
    toast(t("sent"));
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
  $("smsDraft").addEventListener("input", () => {
    $("draftCharCount").textContent = String($("smsDraft").value.length);
    autoGrowTextarea($("smsDraft"));
  });
  $("sendSmsBtn").onclick = async () => {
    const txt = $("smsDraft").value.trim();
    if (!currentThread || !txt) return;
    $("smsDraft").value = "";
    $("draftCharCount").textContent = "0";
    autoGrowTextarea($("smsDraft"));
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
  $("offloadModelBtn").onclick = async () => {
    try {
      $("offloadModelBtn").disabled = true;
      await api("/api/ai/offload", { method:"POST" });
      toast(t("offloadDone"));
      await loadStatus();
    } catch (e) { toast(e.message); }
    finally { $("offloadModelBtn").disabled = false; }
  };

  // --- Bulk SMS (Text phone list + N-column Excel/CSV template personalization + Reports) ---
  function normalizeDigitsStr(raw) {
    const map = { "۰":"0","۱":"1","۲":"2","۳":"3","۴":"4","۵":"5","۶":"6","۷":"7","۸":"8","۹":"9","٠":"0","١":"1","٢":"2","٣":"3","٤":"4","٥":"5","٦":"6","٧":"7","٨":"8","٩":"9","٫":".","،":"." };
    return String(raw || "").replace(/[۰-۹٠-٩٫،]/g, (c) => map[c] || c).replace(",", ".");
  }

  function parseCustomDelaySecondsMs(raw) {
    const n = Number(normalizeDigitsStr(raw).trim());
    if (!Number.isFinite(n) || n < 0) return null;
    return Math.round(Math.min(300, n) * 1000);
  }

  function statusBadgeClass(st) {
    const s = String(st || "").toUpperCase();
    if (s === "DELIVERED" || s === "SENT" || s === "COMPLETED") return "ok";
    if (s === "RETRYING" || s === "RUNNING" || s === "SENDING") return "warn";
    if (s === "FAILED" || s === "STOPPED") return "danger";
    return "soft";
  }

  async function downloadBulkReport(campaignId, format) {
    try {
      const headers = {};
      if (authToken) headers["Authorization"] = "Bearer " + authToken;
      const res = await fetch("/api/bulk/campaigns/" + campaignId + "/export?format=" + encodeURIComponent(format), { headers });
      if (!res.ok) throw new Error("HTTP " + res.status);
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "bulk_report_" + campaignId + (format === "CSV" ? ".csv" : ".txt");
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1500);
    } catch (e) { toast(e.message); }
  }

  async function loadBulkScreen() {
    try {
      const calls = [api("/api/bulk/table"), api("/api/bulk/status")];
      if (!bulkRetryDefaultsLoaded) calls.push(api("/api/settings"));
      const results = await Promise.all(calls);
      const tblRes = results[0];
      const stRes = results[1];
      if (results[2]) {
        bulkRetryEnabled = !!results[2].smsAutoRetryEnabled;
        bulkRetryIntervalSec = Number(results[2].smsRetryIntervalSeconds) || 60;
        bulkRetryMax = results[2].smsMaxRetries != null ? Number(results[2].smsMaxRetries) : 2;
        bulkRetryDefaultsLoaded = true;
      }
      if (tblRes.hasTable) {
        const changed = !bulkTable || bulkTable.fileName !== tblRes.fileName || bulkTable.rowCount !== tblRes.rowCount;
        bulkTable = tblRes;
        if (changed) bulkPhoneCol = tblRes.suggestedPhoneColumnIndex || 0;
      } else {
        bulkTable = null;
      }
      bulkStatus = stRes;
      if (bulkStatus.isRunning && !bulkPollTimer) {
        bulkPollTimer = setInterval(pollBulkStatus, 1200);
      }
    } catch (e) { toast(e.message); }
    if (bulkSubTab === "reports") {
      await loadBulkReports();
    } else {
      renderBulkScreen();
      refreshBulkPreview(false);
    }
  }

  async function loadBulkReports() {
    try {
      const data = await api("/api/bulk/campaigns");
      bulkReports = data.campaigns || [];
    } catch (e) { toast(e.message); }
    renderBulkScreen();
  }

  async function openBulkReportDetail(campaignId) {
    try {
      const data = await api("/api/bulk/campaigns/" + campaignId);
      bulkReportDetail = data;
      bulkReportFilter = "ALL";
      bulkSubTab = "reports";
      renderBulkScreen();
    } catch (e) { toast(e.message); }
  }

  async function pollBulkStatus() {
    try {
      const st = await api("/api/bulk/status");
      bulkStatus = st;
      if (!st.isRunning && bulkPollTimer) {
        clearInterval(bulkPollTimer);
        bulkPollTimer = null;
      }
      if (activeTab === "bulk" && bulkSubTab === "send") renderBulkProgressOnly();
    } catch {}
  }

  function renderBulkProgressOnly() {
    const progHost = $("bulkProgressCard");
    if (!progHost) return;
    progHost.innerHTML = "";
    fillBulkProgressCard(progHost);
  }

  function fillBulkProgressCard(card) {
    const st = bulkStatus || {};
    const head = el("div", "card-row");
    head.appendChild(el("div", "title", t("bulkResults")));
    const badges = el("div", "chip-row");
    badges.appendChild(el("span", "badge ok", t("bulkSent") + ": " + (st.sentCount || 0)));
    if ((st.failedCount || 0) > 0) {
      badges.appendChild(el("span", "badge danger", t("bulkFailed") + ": " + st.failedCount));
    }
    head.appendChild(badges);
    card.appendChild(head);

    if ((st.totalCount || 0) > 0) {
      const bar = el("div", "progress-bar");
      const fill = el("div");
      fill.style.width = Math.min(100, Math.round((st.progress || 0) * 100)) + "%";
      bar.appendChild(fill);
      card.appendChild(bar);
      const statusMeta = (st.processedCount || 0) + " / " + st.totalCount + (st.currentPhone ? " • " + st.currentPhone : "") + (st.lastMessage ? " • " + st.lastMessage : "");
      card.appendChild(el("div", "meta", statusMeta));
    }

    const actions = el("div", "chip-row");
    if (st.isRunning) {
      const stopBtn = el("button", "danger", "■ " + t("bulkStop"));
      stopBtn.onclick = async () => { await api("/api/bulk/stop", { method:"POST" }); pollBulkStatus(); };
      actions.appendChild(stopBtn);
    } else {
      if ((st.activeCampaignId || -1) > 0) {
        const viewBtn = el("button", "primary", "📊 " + t("bulkViewReport"));
        viewBtn.onclick = () => openBulkReportDetail(st.activeCampaignId);
        actions.appendChild(viewBtn);
      }
      if ((st.results || []).length > 0 || st.lastMessage) {
        const clrBtn = el("button", "ghost", t("bulkClearResults"));
        clrBtn.onclick = async () => {
          await api("/api/bulk/clear", { method:"POST", body:JSON.stringify({ clearTable: false }) });
          bulkStatus = { isRunning: false, activeCampaignId: -1, totalCount: 0, processedCount: 0, sentCount: 0, failedCount: 0, progress: 0, currentPhone: "", lastMessage: "", results: [] };
          renderBulkProgressOnly();
        };
        actions.appendChild(clrBtn);
      }
    }
    if (actions.children.length > 0) card.appendChild(actions);

    (st.results || []).slice().reverse().slice(0, 60).forEach((r) => {
      const row = el("div", "card-row");
      row.style.borderTop = "1px solid var(--border)";
      row.style.paddingTop = "6px";
      const left = el("div", "chip-row");
      left.appendChild(el("span", "meta", "#" + r.rowIndex));
      left.appendChild(phoneEl(r.phoneNumber));
      row.appendChild(left);
      const badge = el("span", "badge " + (r.success ? "ok" : "danger"), r.success ? t("bulkSent") : (r.error || t("bulkFailed")));
      row.appendChild(badge);
      card.appendChild(row);
    });
  }

  let bulkPreviewTimer = null;
  function scheduleBulkPreviewRefresh() {
    clearTimeout(bulkPreviewTimer);
    bulkPreviewTimer = setTimeout(() => refreshBulkPreview(true), 220);
  }

  async function refreshBulkPreview(updateDomOnly) {
    try {
      const body = {
        useTextList: bulkMode === "text",
        rawText: bulkRawText,
        phoneColumnIndex: bulkPhoneCol,
        template: bulkTemplate,
        deduplicate: bulkDeduplicate,
        limit: 50
      };
      if (bulkMode === "file" && !bulkTable) {
        bulkPreviewItems = []; bulkPreviewTotal = 0; bulkPreviewIdx = 0;
      } else {
        const res = await api("/api/bulk/preview", { method:"POST", body:JSON.stringify(body) });
        bulkPreviewItems = res.items || [];
        bulkPreviewTotal = res.totalCount || 0;
        if (bulkPreviewIdx >= bulkPreviewItems.length) bulkPreviewIdx = 0;
      }
      if (activeTab === "bulk" && bulkSubTab === "send") renderBulkPreviewBoxOnly();
    } catch {
      bulkPreviewItems = []; bulkPreviewTotal = 0;
      if (activeTab === "bulk" && bulkSubTab === "send") renderBulkPreviewBoxOnly();
    }
  }

  function renderBulkPreviewBoxOnly() {
    const host = $("bulkPreviewHost");
    if (!host) return;
    host.innerHTML = "";
    const sendBtn = $("bulkStartSendBtn");
    if (sendBtn) {
      sendBtn.textContent = "📤 " + t("bulkSend") + " (" + bulkPreviewTotal + ")";
      sendBtn.disabled = bulkStatus.isRunning || bulkPreviewTotal === 0;
    }
    const header = el("div", "card-row");
    header.appendChild(el("div", "title", t("bulkPreview") + " (" + bulkPreviewTotal + ")"));
    if (bulkPreviewItems.length > 1) {
      const nav = el("div", "chip-row");
      const prevBtn = el("button", "ghost", "‹");
      prevBtn.disabled = bulkPreviewIdx <= 0;
      prevBtn.onclick = () => { if (bulkPreviewIdx > 0) { bulkPreviewIdx--; renderBulkPreviewBoxOnly(); } };
      const counter = el("span", "meta", (bulkPreviewIdx + 1) + " / " + bulkPreviewItems.length);
      const nextBtn = el("button", "ghost", "›");
      nextBtn.disabled = bulkPreviewIdx >= bulkPreviewItems.length - 1;
      nextBtn.onclick = () => { if (bulkPreviewIdx < bulkPreviewItems.length - 1) { bulkPreviewIdx++; renderBulkPreviewBoxOnly(); } };
      nav.appendChild(prevBtn); nav.appendChild(counter); nav.appendChild(nextBtn);
      header.appendChild(nav);
    }
    host.appendChild(header);
    const cur = bulkPreviewItems[bulkPreviewIdx];
    if (!cur) {
      host.appendChild(el("div", "meta", t("bulkNoRecipients")));
      return;
    }
    const topLine = el("div", "chip-row");
    topLine.appendChild(el("span", "badge soft", "#" + cur.rowIndex));
    topLine.appendChild(phoneEl(cur.phoneNumber));
    host.appendChild(topLine);
    const msg = el("div", "bulk-preview-text", cur.messageBody);
    host.appendChild(msg);
  }

  function renderBulkReportsView(wrap) {
    if (bulkReportDetail && bulkReportDetail.campaign) {
      const camp = bulkReportDetail.campaign;
      const items = bulkReportDetail.items || [];

      const topCard = el("div", "setting-card");
      const headRow = el("div", "card-row");
      const backBtn = el("button", "ghost", "← " + t("bulkBackToList"));
      backBtn.onclick = () => { bulkReportDetail = null; loadBulkReports(); };
      headRow.appendChild(backBtn);
      headRow.appendChild(el("span", "badge " + statusBadgeClass(camp.status), camp.status));
      topCard.appendChild(headRow);

      topCard.appendChild(el("div", "title bidi", camp.title));
      const metaBits = [fmtTime(camp.startedAtMs), (camp.delayMs / 1000) + "s"];
      if (camp.retryEnabled) metaBits.push("↻ " + camp.maxRetries + "x / " + camp.retryIntervalSeconds + "s");
      topCard.appendChild(el("div", "meta", metaBits.join(" • ")));

      const counts = { DELIVERED: 0, SENT: 0, RETRYING: 0, FAILED: 0, PENDING: 0 };
      let retriedCount = 0;
      items.forEach((it) => {
        if (counts[it.status] !== undefined) counts[it.status]++;
        if (it.attemptCount > 1) retriedCount++;
      });
      const pills = el("div", "stat-pills");
      pills.appendChild(el("span", "badge soft", t("bulkTotal") + ": " + items.length));
      pills.appendChild(el("span", "badge ok", t("bulkDelivered") + ": " + counts.DELIVERED));
      pills.appendChild(el("span", "badge ok", t("bulkSent") + ": " + counts.SENT));
      if (counts.RETRYING > 0) pills.appendChild(el("span", "badge warn", t("bulkRetrying") + ": " + counts.RETRYING));
      if (counts.FAILED > 0) pills.appendChild(el("span", "badge danger", t("bulkFailed") + ": " + counts.FAILED));
      if (retriedCount > 0) pills.appendChild(el("span", "badge soft", t("bulkRetried") + ": " + retriedCount));
      topCard.appendChild(pills);

      const actRow = el("div", "chip-row");
      if (counts.FAILED > 0 || counts.RETRYING > 0) {
        const rfBtn = el("button", "primary", "↻ " + t("bulkRetryFailedNow"));
        rfBtn.onclick = async () => {
          rfBtn.disabled = true;
          try {
            const r = await api("/api/bulk/campaigns/" + camp.id + "/retry-failed", { method: "POST" });
            toast(t("bulkSent") + ": " + (r.sentCount || 0));
            await openBulkReportDetail(camp.id);
          } catch (e) { toast(e.message); rfBtn.disabled = false; }
        };
        actRow.appendChild(rfBtn);
      }
      const csvBtn = el("button", "ghost", "⬇ " + t("bulkExportCsv"));
      csvBtn.onclick = () => downloadBulkReport(camp.id, "CSV");
      const txtBtn = el("button", "ghost", "⬇ " + t("bulkExportTxt"));
      txtBtn.onclick = () => downloadBulkReport(camp.id, "TEXT");
      const delBtn = el("button", "danger", t("del"));
      delBtn.onclick = async () => {
        if (!confirm(t("confirmDel"))) return;
        await api("/api/bulk/campaigns/" + camp.id, { method: "DELETE" });
        bulkReportDetail = null;
        await loadBulkReports();
      };
      actRow.appendChild(csvBtn);
      actRow.appendChild(txtBtn);
      actRow.appendChild(delBtn);
      topCard.appendChild(actRow);

      const filterRow = el("div", "chip-row");
      [["ALL", t("bulkAll")], ["DELIVERED", t("bulkDelivered")], ["SENT", t("bulkSent")], ["RETRYING", t("bulkRetrying")], ["FAILED", t("bulkFailed")]].forEach(([code, lbl]) => {
        const b = el("button", "chip" + (bulkReportFilter === code ? " active" : ""), lbl);
        b.onclick = () => { bulkReportFilter = code; renderBulkScreen(); };
        filterRow.appendChild(b);
      });
      topCard.appendChild(filterRow);
      wrap.appendChild(topCard);

      const filtered = bulkReportFilter === "ALL" ? items : items.filter((it) => it.status === bulkReportFilter);
      if (!filtered.length) {
        wrap.appendChild(el("div", "empty", t("noData")));
        return;
      }
      filtered.forEach((it) => {
        const itemCard = el("div", "setting-card");
        itemCard.style.padding = "11px 13px";
        itemCard.style.gap = "6px";
        const rTop = el("div", "card-row");
        const left = el("div", "chip-row");
        left.appendChild(el("span", "meta", "#" + it.rowIndex));
        left.appendChild(phoneEl(it.phoneNumber));
        left.appendChild(el("span", "meta", it.attemptCount + " " + t("bulkAttempts")));
        rTop.appendChild(left);
        rTop.appendChild(el("span", "badge " + statusBadgeClass(it.status), it.status));
        itemCard.appendChild(rTop);

        const bodyEl = el("div", "snippet bidi", it.messageBody || "");
        bodyEl.style.webkitLineClamp = "3";
        itemCard.appendChild(bodyEl);
        if (it.lastError) {
          const errEl = el("div", "meta", it.lastError);
          errEl.style.color = "var(--danger)";
          itemCard.appendChild(errEl);
        }

        const logs = Array.isArray(it.attemptsLog) ? it.attemptsLog : [];
        if (logs.length > 0) {
          const logBox = el("div", "retry-log hidden");
          logs.forEach((lg) => {
            const lr = el("div", "retry-log-entry");
            const lgLeft = el("span", null, "#" + lg.attempt + " • " + lg.status + (lg.error ? " — " + lg.error : ""));
            lr.appendChild(lgLeft);
            lr.appendChild(el("span", "meta", fmtTime(lg.atMs)));
            logBox.appendChild(lr);
          });
          const toggleBtn = el("button", "ghost", "▸ " + t("bulkAttemptLog") + " (" + logs.length + ")");
          toggleBtn.style.alignSelf = "flex-start";
          toggleBtn.style.fontSize = ".78rem";
          toggleBtn.onclick = () => {
            const hidden = logBox.classList.toggle("hidden");
            toggleBtn.textContent = (hidden ? "▸ " : "▾ ") + t("bulkAttemptLog") + " (" + logs.length + ")";
          };
          itemCard.appendChild(toggleBtn);
          itemCard.appendChild(logBox);
        }
        wrap.appendChild(itemCard);
      });
      return;
    }

    // Campaigns list
    if (!bulkReports.length) {
      wrap.appendChild(el("div", "empty", t("bulkReportsEmpty")));
      return;
    }
    bulkReports.forEach((c) => {
      const card = el("div", "card");
      const top = el("div", "card-row");
      top.appendChild(el("div", "title bidi", c.title));
      top.appendChild(el("span", "badge " + statusBadgeClass(c.status), c.status));
      card.appendChild(top);
      const subBits = [c.sourceType, fmtTime(c.startedAtMs)];
      if (c.retryEnabled) subBits.push("↻ " + c.maxRetries + "x/" + c.retryIntervalSeconds + "s");
      card.appendChild(el("div", "meta", subBits.join(" • ")));
      const pills = el("div", "stat-pills");
      pills.appendChild(el("span", "badge soft", t("bulkTotal") + ": " + c.totalCount));
      pills.appendChild(el("span", "badge ok", t("bulkDelivered") + ": " + c.deliveredCount));
      pills.appendChild(el("span", "badge ok", t("bulkSent") + ": " + c.sentCount));
      if (c.retryingCount > 0) pills.appendChild(el("span", "badge warn", t("bulkRetrying") + ": " + c.retryingCount));
      if (c.failedCount > 0) pills.appendChild(el("span", "badge danger", t("bulkFailed") + ": " + c.failedCount));
      if (c.retriedItemCount > 0) pills.appendChild(el("span", "badge soft", t("bulkRetried") + ": " + c.retriedItemCount));
      card.appendChild(pills);
      card.onclick = () => openBulkReportDetail(c.id);
      wrap.appendChild(card);
    });
  }

  function renderBulkScreen() {
    const area = $("bulkArea");
    area.innerHTML = "";
    const wrap = el("div");
    wrap.style.maxWidth = "960px";
    wrap.style.width = "100%";
    wrap.style.margin = "0 auto";
    wrap.style.display = "flex";
    wrap.style.flexDirection = "column";
    wrap.style.gap = "12px";

    // Header + sub-tabs (New Campaign / Reports)
    const headCard = el("div", "setting-card");
    const titleRow = el("div", "card-row");
    titleRow.appendChild(el("div", "title", t("bulkTitle")));
    const subTabs = el("div", "bulk-subtabs");
    const sendTabBtn = el("button", bulkSubTab === "send" ? "primary" : "ghost", "📤 " + t("bulkTabSend"));
    sendTabBtn.onclick = () => { bulkSubTab = "send"; bulkReportDetail = null; renderBulkScreen(); refreshBulkPreview(true); };
    const repTabBtn = el("button", bulkSubTab === "reports" ? "primary" : "ghost", "📊 " + t("bulkTabReports"));
    repTabBtn.onclick = () => { bulkSubTab = "reports"; bulkReportDetail = null; loadBulkReports(); };
    subTabs.appendChild(sendTabBtn);
    subTabs.appendChild(repTabBtn);
    titleRow.appendChild(subTabs);
    headCard.appendChild(titleRow);

    if (bulkSubTab === "reports") {
      wrap.appendChild(headCard);
      renderBulkReportsView(wrap);
      area.appendChild(wrap);
      return;
    }

    const modeRow = el("div", "chip-row");
    const textBtn = el("button", bulkMode === "text" ? "primary" : "ghost", "📝 " + t("bulkModeText"));
    textBtn.onclick = () => { bulkMode = "text"; renderBulkScreen(); refreshBulkPreview(true); };
    const fileBtn = el("button", bulkMode === "file" ? "primary" : "ghost", "📊 " + t("bulkModeFile"));
    fileBtn.onclick = () => { bulkMode = "file"; renderBulkScreen(); refreshBulkPreview(true); };
    modeRow.appendChild(textBtn); modeRow.appendChild(fileBtn);
    headCard.appendChild(modeRow);

    const dedupLbl = el("label", "chip-row");
    dedupLbl.style.cursor = "pointer";
    const dedupCb = document.createElement("input");
    dedupCb.type = "checkbox"; dedupCb.checked = bulkDeduplicate;
    dedupCb.onchange = () => { bulkDeduplicate = dedupCb.checked; scheduleBulkPreviewRefresh(); };
    dedupLbl.appendChild(dedupCb); dedupLbl.appendChild(document.createTextNode(t("bulkDedup")));
    headCard.appendChild(dedupLbl);
    wrap.appendChild(headCard);

    if (bulkMode === "text") {
      const textCard = el("div", "setting-card");
      const lbl = el("label", "field", t("bulkModeText"));
      const ta = document.createElement("textarea");
      ta.rows = 5; ta.dir = "ltr"; ta.placeholder = t("bulkPhonesHint");
      ta.value = bulkRawText;
      ta.oninput = () => { bulkRawText = ta.value; scheduleBulkPreviewRefresh(); };
      lbl.appendChild(ta);
      textCard.appendChild(lbl);
      wrap.appendChild(textCard);
    } else {
      const fileCard = el("div", "setting-card");
      fileCard.appendChild(el("div", "meta", t("bulkFileHint")));
      const uploadRow = el("div", "chip-row");
      const pickBtn = el("button", "primary", "📂 " + t("bulkPickFile"));
      const fileInput = document.createElement("input");
      fileInput.type = "file";
      fileInput.accept = ".xlsx,.csv,.tsv,.txt";
      fileInput.className = "hidden";
      fileInput.onchange = () => {
        const f = fileInput.files && fileInput.files[0];
        if (!f) return;
        const reader = new FileReader();
        reader.onload = async () => {
          try {
            const dataUrl = String(reader.result || "");
            const res = await api("/api/bulk/parse-file", {
              method: "POST",
              body: JSON.stringify({ fileName: f.name, base64Data: dataUrl })
            });
            bulkTable = res;
            bulkPhoneCol = res.suggestedPhoneColumnIndex || 0;
            bulkPreviewIdx = 0;
            toast(res.rowCount + " " + t("bulkRows"));
            renderBulkScreen();
            refreshBulkPreview(true);
          } catch (err) { toast(err.message); }
        };
        reader.readAsDataURL(f);
      };
      pickBtn.onclick = () => fileInput.click();
      uploadRow.appendChild(pickBtn);
      uploadRow.appendChild(fileInput);
      if (bulkTable) {
        const clr = el("button", "ghost", t("bulkClearFile"));
        clr.onclick = async () => {
          await api("/api/bulk/clear", { method:"POST", body:JSON.stringify({ clearTable: true }) });
          bulkTable = null; bulkPreviewIdx = 0;
          renderBulkScreen(); refreshBulkPreview(true);
        };
        uploadRow.appendChild(clr);
      }
      fileCard.appendChild(uploadRow);

      if (bulkTable) {
        const info = el("div", "meta", (bulkTable.fileName || "") + " • " + bulkTable.rowCount + " " + t("bulkRows") + " • " + (bulkTable.headers || []).length + " " + t("bulkCols"));
        fileCard.appendChild(info);

        // Phone column selector
        fileCard.appendChild(el("div", "meta", t("bulkPhoneCol")));
        const colRow = el("div", "chip-row");
        (bulkTable.headers || []).forEach((h, idx) => {
          const b = el("button", idx === bulkPhoneCol ? "primary" : "ghost", h);
          b.onclick = () => { bulkPhoneCol = idx; renderBulkScreen(); refreshBulkPreview(true); };
          colRow.appendChild(b);
        });
        fileCard.appendChild(colRow);

        // Placeholder insert chips (ONLY in Excel/CSV File mode!)
        fileCard.appendChild(el("div", "meta", t("bulkPlaceholders")));
        const phRow = el("div", "chip-row");
        (bulkTable.headers || []).forEach((h) => {
          const chip = el("button", "ghost", "{" + h + "}");
          chip.style.border = "1px solid var(--primary)";
          chip.style.color = "var(--primary)";
          chip.onclick = () => {
            const ta = $("bulkTemplateInput");
            const token = "{" + h + "}";
            if (ta) {
              const s = ta.selectionStart != null ? ta.selectionStart : ta.value.length;
              const e = ta.selectionEnd != null ? ta.selectionEnd : s;
              ta.value = ta.value.slice(0, s) + token + ta.value.slice(e);
              ta.selectionStart = ta.selectionEnd = s + token.length;
              ta.focus();
              bulkTemplate = ta.value;
            } else {
              bulkTemplate += token;
            }
            scheduleBulkPreviewRefresh();
          };
          phRow.appendChild(chip);
        });
        fileCard.appendChild(phRow);

        // Sample table preview
        if ((bulkTable.previewRows || []).length > 0) {
          const tw = el("div", "bulk-table-wrap");
          const tbl = el("table", "bulk-table");
          const thead = el("thead");
          const htr = el("tr");
          (bulkTable.headers || []).forEach((h) => htr.appendChild(el("th", null, h)));
          thead.appendChild(htr); tbl.appendChild(thead);
          const tbody = el("tbody");
          bulkTable.previewRows.slice(0, 8).forEach((r) => {
            const tr = el("tr");
            (bulkTable.headers || []).forEach((_, idx) => tr.appendChild(el("td", null, r[idx] || "")));
            tbody.appendChild(tr);
          });
          tbl.appendChild(tbody); tw.appendChild(tbl);
          fileCard.appendChild(tw);
        }
      }
      wrap.appendChild(fileCard);
    }

    // Message & controls (plain text in Text mode; {} template ONLY in File mode)
    const tplCard = el("div", "setting-card");
    const isTextMode = bulkMode === "text";
    if (isTextMode) {
      const note = el("div", "meta", t("bulkPlainModeNote"));
      note.style.padding = "8px 10px";
      note.style.borderRadius = "10px";
      note.style.background = "var(--surface2)";
      tplCard.appendChild(note);
    }
    const tplLbl = el("label", "field", isTextMode ? t("bulkPlainMsgLabel") : t("bulkTemplateLabel"));
    const tplTa = document.createElement("textarea");
    tplTa.id = "bulkTemplateInput";
    tplTa.rows = 5;
    tplTa.dir = "auto";
    tplTa.placeholder = isTextMode ? t("bulkPlainMsgHint") : t("bulkTemplateHint");
    tplTa.value = bulkTemplate;
    tplTa.style.minHeight = "110px";
    tplTa.style.unicodeBidi = "plaintext";
    tplTa.oninput = () => { bulkTemplate = tplTa.value; scheduleBulkPreviewRefresh(); };
    tplLbl.appendChild(tplTa);
    tplCard.appendChild(tplLbl);

    // Custom delay input in seconds (replaces preset dropdown)
    const delayRow = el("div", "chip-row");
    delayRow.appendChild(el("span", "meta", t("bulkDelay")));
    const delayInp = document.createElement("input");
    delayInp.id = "bulkDelayInput";
    delayInp.type = "number";
    delayInp.step = "0.1";
    delayInp.min = "0";
    delayInp.max = "300";
    delayInp.dir = "ltr";
    delayInp.style.width = "110px";
    delayInp.value = String((bulkDelayMs / 1000).toFixed(bulkDelayMs % 1000 === 0 ? 0 : 1));
    delayInp.oninput = () => {
      const parsed = parseCustomDelaySecondsMs(delayInp.value);
      if (parsed !== null) bulkDelayMs = parsed;
    };
    delayRow.appendChild(delayInp);
    const refBtn = el("button", "ghost", "↻ " + t("bulkRefreshPreview"));
    refBtn.onclick = () => refreshBulkPreview(true);
    delayRow.appendChild(refBtn);
    tplCard.appendChild(delayRow);

    // Per-campaign Auto-Retry controls
    const retryBox = el("div");
    retryBox.style.padding = "10px 12px";
    retryBox.style.borderRadius = "12px";
    retryBox.style.background = "var(--surface2)";
    retryBox.style.border = "1px solid var(--border)";
    retryBox.style.display = "flex";
    retryBox.style.flexDirection = "column";
    retryBox.style.gap = "8px";
    const rtLbl = el("label", "chip-row");
    rtLbl.style.cursor = "pointer";
    const rtCb = document.createElement("input");
    rtCb.id = "bulkRetryEnabled";
    rtCb.type = "checkbox";
    rtCb.checked = bulkRetryEnabled;
    rtCb.onchange = () => { bulkRetryEnabled = rtCb.checked; renderBulkScreen(); };
    rtLbl.appendChild(rtCb);
    rtLbl.appendChild(document.createTextNode(t("bulkRetryTitle")));
    retryBox.appendChild(rtLbl);
    if (bulkRetryEnabled) {
      const rFields = el("div", "chip-row");
      const intWrap = el("label", "field", t("retryIntervalSec"));
      const intInp = document.createElement("input");
      intInp.id = "bulkRetryIntervalInput";
      intInp.type = "number"; intInp.min = "5"; intInp.max = "86400"; intInp.dir = "ltr"; intInp.style.width = "120px";
      intInp.value = String(bulkRetryIntervalSec);
      intInp.oninput = () => { bulkRetryIntervalSec = Math.max(5, Math.min(86400, Number(normalizeDigitsStr(intInp.value)) || 60)); };
      intWrap.appendChild(intInp);
      const maxWrap = el("label", "field", t("retryMaxCount"));
      const maxInp = document.createElement("input");
      maxInp.id = "bulkRetryMaxInput";
      maxInp.type = "number"; maxInp.min = "0"; maxInp.max = "10"; maxInp.dir = "ltr"; maxInp.style.width = "100px";
      maxInp.value = String(bulkRetryMax);
      maxInp.oninput = () => { bulkRetryMax = Math.max(0, Math.min(10, Number(normalizeDigitsStr(maxInp.value)) || 0)); };
      maxWrap.appendChild(maxInp);
      rFields.appendChild(intWrap);
      rFields.appendChild(maxWrap);
      retryBox.appendChild(rFields);
    }
    tplCard.appendChild(retryBox);

    const previewHost = el("div", "bulk-preview-box");
    previewHost.id = "bulkPreviewHost";
    tplCard.appendChild(previewHost);

    const sendBtn = el("button", "primary", "📤 " + t("bulkSend") + " (" + bulkPreviewTotal + ")");
    sendBtn.id = "bulkStartSendBtn";
    sendBtn.style.minHeight = "48px";
    sendBtn.disabled = bulkStatus.isRunning || bulkPreviewTotal === 0;
    sendBtn.onclick = async () => {
      if (bulkPreviewTotal <= 0) { toast(t("bulkNoRecipients")); return; }
      const parsedDelay = parseCustomDelaySecondsMs(delayInp.value);
      const finalDelayMs = parsedDelay !== null ? parsedDelay : bulkDelayMs;
      bulkDelayMs = finalDelayMs;
      if (!confirm(t("bulkConfirm") + " (" + bulkPreviewTotal + ")")) return;
      try {
        await api("/api/bulk/send", {
          method: "POST",
          body: JSON.stringify({
            useTextList: bulkMode === "text",
            rawText: bulkRawText,
            phoneColumnIndex: bulkPhoneCol,
            sourceLabel: bulkMode === "file" ? (bulkTable?.fileName || "") : "",
            template: bulkTemplate,
            deduplicate: bulkDeduplicate,
            delayMs: finalDelayMs,
            retryEnabled: bulkRetryEnabled,
            retryIntervalSeconds: bulkRetryIntervalSec,
            maxRetries: bulkRetryMax
          })
        });
        if (!bulkPollTimer) bulkPollTimer = setInterval(pollBulkStatus, 1200);
        await pollBulkStatus();
      } catch (err) { toast(err.message); }
    };
    tplCard.appendChild(sendBtn);
    wrap.appendChild(tplCard);

    const progCard = el("div", "setting-card");
    progCard.id = "bulkProgressCard";
    fillBulkProgressCard(progCard);
    wrap.appendChild(progCard);

    area.appendChild(wrap);
    renderBulkPreviewBoxOnly();
  }

  bindScrollToBottomButtons();
  setInterval(() => { if (authToken) loadStatus(); }, 8000);
  setInterval(() => { if (authToken) pollLiveEvents(); }, 3000);
})();
</script>
</body>
</html>
""".trimIndent()
}
