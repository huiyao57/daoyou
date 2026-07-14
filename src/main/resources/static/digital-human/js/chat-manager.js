// src/main/resources/static/digital-human/js/chat-manager.js

(function() {
    'use strict';

    window.ChatManager = {
        dialogOpen: false,
        messagesContainer: null,

        init: function() {
            this.setupEventListeners();
        },

        setupEventListeners: function() {
            const container = document.getElementById('digital-human-container');
            if (container) {
                container.addEventListener('click', () => {
                    if (!this.dialogOpen) {
                        this.openChatDialog();
                    }
                });
            }
        },

        openChatDialog: function() {
            this.dialogOpen = true;

            const dialog = document.createElement('div');
            dialog.id = 'chat-dialog';
            dialog.style.cssText = `
                position: fixed;
                left: 230px;
                bottom: 20px;
                width: 380px;
                height: 550px;
                background: white;
                border-radius: 15px;
                box-shadow: 0 10px 40px rgba(0,0,0,0.2);
                z-index: 10000;
                display: flex;
                flex-direction: column;
                animation: slideIn 0.3s ease;
            `;

            dialog.innerHTML = `
                <div style="background:#1e3c4f;color:white;padding:15px 20px;display:flex;justify-content:space-between;align-items:center;border-radius:15px 15px 0 0;">
                    <span style="font-weight:600;font-size:16px;">🏛️ 灵山智能导游</span>
                    <button id="close-chat" style="background:none;border:none;color:white;font-size:24px;cursor:pointer;line-height:1;">×</button>
                </div>
                <div id="messages" style="flex:1;padding:20px;overflow-y:auto;background:#f8f9fa;">
                    <div style="background:#1e3c4f;color:white;padding:12px 15px;border-radius:12px 12px 12px 0;max-width:85%;margin-bottom:15px;line-height:1.6;">
                        您好！我是灵山胜境智能导游，您可以文字输入或点击麦克风语音提问哦~
                    </div>
                </div>
                <div style="padding:15px;background:white;border-top:1px solid #eee;display:flex;gap:10px;border-radius:0 0 15px 15px;">
                    <button id="voice-btn" style="width:40px;height:40px;border-radius:50%;background:#ff6b6b;color:white;border:none;cursor:pointer;font-size:18px;">🎤</button>
                    <input id="chat-input" type="text" placeholder="请输入您的问题..." style="flex:1;padding:10px 15px;border:1px solid #ddd;border-radius:20px;outline:none;font-size:14px;" />
                    <button id="send-btn" style="width:40px;height:40px;border-radius:50%;background:#1e3c4f;color:white;border:none;cursor:pointer;font-size:16px;">➤</button>
                </div>
                <div id="listening-indicator" style="display:none;position:absolute;top:60px;left:50%;transform:translateX(-50%);background:#ff6b6b;color:white;padding:8px 20px;border-radius:20px;font-size:14px;z-index:10001;">
                    🔴 正在聆听...
                </div>
            `;

            const style = document.createElement('style');
            style.textContent = `
                @keyframes slideIn {
                    from { opacity: 0; transform: translateY(20px); }
                    to { opacity: 1; transform: translateY(0); }
                }
            `;
            document.head.appendChild(style);
            document.body.appendChild(dialog);

            this.messagesContainer = document.getElementById('messages');

            document.getElementById('close-chat').onclick = () => {
                this.closeChatDialog();
            };

            document.getElementById('send-btn').onclick = () => {
                this.sendTextMessage();
            };

            document.getElementById('chat-input').onkeypress = (e) => {
                if (e.key === 'Enter') this.sendTextMessage();
            };

            document.getElementById('voice-btn').onclick = () => {
                if (window.VoiceInteraction) {
                    if (window.VoiceInteraction.isListening) {
                        window.VoiceInteraction.stopListening();
                    } else {
                        window.VoiceInteraction.startListening();
                    }
                }
            };

            setTimeout(() => {
                document.getElementById('chat-input').focus();
            }, 100);
        },

        closeChatDialog: function() {
            this.dialogOpen = false;
            const dialog = document.getElementById('chat-dialog');
            if (dialog) {
                dialog.remove();
            }
        },

        sendTextMessage: function() {
            const input = document.getElementById('chat-input');
            const text = input.value.trim();

            if (!text) return;

            input.value = '';

            if (window.VoiceInteraction) {
                window.VoiceInteraction.handleUserInput(text);
            }
        },

        addMessage: function(role, text) {
            if (!this.messagesContainer) return;

            const messageDiv = document.createElement('div');
            messageDiv.style.cssText = role === 'user'
                ? 'text-align:right;margin-bottom:15px;'
                : 'margin-bottom:15px;';

            const bubble = document.createElement('span');
            bubble.style.cssText = role === 'user'
                ? 'display:inline-block;background:#2d8cf0;color:white;padding:10px 15px;border-radius:12px 12px 0 12px;max-width:85%;line-height:1.6;'
                : 'display:inline-block;background:white;padding:10px 15px;border-radius:12px 12px 12px 0;max-width:85%;line-height:1.6;box-shadow:0 2px 5px rgba(0,0,0,0.05);';

            bubble.textContent = text;
            messageDiv.appendChild(bubble);
            this.messagesContainer.appendChild(messageDiv);
            this.messagesContainer.scrollTop = this.messagesContainer.scrollHeight;
        }
    };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => window.ChatManager.init());
    } else {
        window.ChatManager.init();
    }
})();
