// chat.js - 完全适配灵山官网主题色（无白边 + 圆角 + 清晰注释）
window.ChatDialog = (function() {
  let dialog = null;

  // 你的官网核心配色
  const THEME_PRIMARY = "#1e3c4f";
  const THEME_HOVER = "#2c4b5e";
  const THEME_BG = "#f8f9fa";
  const THEME_TEXT = "#2c3e4e";

  // 创建对话框
  function create() {
    if (dialog) return;
    
    dialog = document.createElement("div");
    dialog.id = "lingshan-ai-dialog";
    dialog.style.cssText = `
      position: fixed;
      left: 200px;
      bottom: 20px;
      /* 🔥 聊天框总宽度：修改这里的数字即可控制宽度 */
      width: 320px;
      /* 🔥 聊天框高度：控制整体高度 */
      height: 480px;
      background: #ffffff;
      /* 🔥 圆角大小：修改这里控制圆角（0=直角，越大越圆） */
      border-radius: 12px;
      /* 🔥 已删除白边：原来的 border 全部去掉，无多余白边 */
      box-shadow: 0 0 30px rgba(0,0,0,0.08);
      z-index: 9998;
      display: none;
      flex-direction: column;
      overflow: hidden;
    `;
    dialog.innerHTML = `
      <!-- 顶部栏 -->
      <div style="background:${THEME_PRIMARY};color:#fff;padding:16px 20px;display:flex;justify-content:space-between;align-items:center;font-weight:500;letter-spacing:1px;">
        <span>灵山智能导游</span>
        <button onclick="ChatDialog.close()" style="background:none;border:none;color:#fff;font-size:20px;cursor:pointer;">×</button>
      </div>
      <!-- 内容区 -->
      <div style="flex:1;padding:20px;background:${THEME_BG};overflow-y:auto;font-size:14px;color:${THEME_TEXT};line-height:1.8;">
        <div style="background:${THEME_PRIMARY};color:#fff;padding:10px 15px;border-radius:8px;max-width:85%;display:inline-block;">
          您好！我是灵山胜境智能导游
        </div>
      </div>
      <!-- 输入框区 -->
      <div style="padding:15px 20px;background:#fff;display:flex;gap:10px;align-items:center;">
        <input placeholder="请输入问题..." style="flex:1;padding:12px 16px;border:1px solid rgba(30,60,79,0.15);border-radius:6px;outline:none;font-size:14px;" onfocus="this.style.borderColor='${THEME_PRIMARY}'" onblur="this.style.borderColor='rgba(30,60,79,0.15)'">
        <button style="width:44px;height:44px;border-radius:6px;background:${THEME_PRIMARY};color:#fff;border:none;cursor:pointer;transition:0.3s;" onmouseover="this.style.background='${THEME_HOVER}'" onmouseout="this.style.background='${THEME_PRIMARY}'">➤</button>
      </div>
    `;
    document.body.appendChild(dialog);
  }

  // 打开对话框
  function open() {
    create();
    dialog.style.display = "flex";
  }

  // 关闭对话框
  function close() {
    if (dialog) dialog.style.display = "none";
  }

  return { open, close };
})();