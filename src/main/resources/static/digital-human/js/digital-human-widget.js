(function() {
    'use strict';

    console.log('🔥🔥🔥 digital-human-widget.js 已加载 🔥🔥🔥');

    if (window.DigitalHumanWidgetInitialized) return;
    window.DigitalHumanWidgetInitialized = true;

    let app = null;
    let live2dModel = null;
    let chatDialogOpen = false;
    let isSpeaking = false;

    const CONFIG = {
        canvasWidth: 320,
        canvasHeight: 560,
        zIndex: 9999
    };

    function loadScript(src) {
        return new Promise((resolve, reject) => {
            const script = document.createElement('script');
            script.src = src;
            script.async = false;
            script.onload = resolve;
            script.onerror = () => reject(new Error(`加载失败: ${src}`));
            document.head.appendChild(script);
        });
    }

    async function initDigitalHuman() {
        try {
            console.log('🚀 开始初始化数字人...');

            await new Promise((resolve, reject) => {
                const pixiScript = document.createElement('script');
                pixiScript.src = '/digital-human/js/pixi.min.js';
                pixiScript.onload = () => {
                    console.log('✓ PixiJS 加载完成，正在挂载 Live2D 插件...');

                    const live2dScript = document.createElement('script');
                    live2dScript.src = '/digital-human/js/live2d.min.js';
                    live2dScript.onload = () => {
                        console.log('✓ Live2D 插件挂载完成');
                        resolve();
                    };
                    live2dScript.onerror = () => reject(new Error('加载 live2d.min.js 失败'));
                    document.head.appendChild(live2dScript);
                };
                pixiScript.onerror = () => reject(new Error('加载 pixi.min.js 失败'));
                document.head.appendChild(pixiScript);
            });

            await loadScript('/digital-human/js/live2dcubismcore.min.js');
            console.log('✓ Live2D Core 加载完成');

            await loadScript('/digital-human/js/cubism4.min.js');
            console.log('✓ Cubism 4 框架加载完成');

            await loadScript('/digital-human/js/live2d-manager.js');
            console.log('✓ Live2D 管理器加载完成');

            await loadScript('/digital-human/js/voice-interaction.js');
            console.log('✓ 语音交互模块加载完成');

            await loadScript('/digital-human/js/chat-manager.js');
            console.log('✓ 聊天管理器加载完成');

            await new Promise(resolve => setTimeout(resolve, 500));

            console.log('🔍 检查环境:', {
                PIXI_Exists: typeof PIXI !== 'undefined',
                PIXI_Live2D_Exists: typeof PIXI !== 'undefined' && !!PIXI.live2d
            });

            if (!PIXI || !PIXI.live2d) {
                throw new Error('环境检查失败：PIXI.live2d 未定义。请检查浏览器控制台是否有语法错误。');
            }

            createContainer();
            await loadLive2DModel();
            console.log('✅ 数字人初始化成功');

        } catch (error) {
            console.error('❌ 数字人失败:', error);
            showErrorMessage('数字人加载失败: ' + error.message);
        }
    }
    function createContainer() {
        const container = document.createElement('div');
        container.id = 'digital-human-container';
        container.style.cssText = `
            position: fixed; left: 10px; bottom: 0;
            width: ${CONFIG.canvasWidth}px; height: ${CONFIG.canvasHeight}px;
            max-height: 100vh;
            z-index: ${CONFIG.zIndex}; pointer-events: auto;
            user-select: none;
            -webkit-user-select: none;
        `;

        const canvas = document.createElement('canvas');
        canvas.id = 'digital-human-canvas';
        canvas.style.cssText = 'width:100%;height:100%;pointer-events:none;display:block;';
        container.appendChild(canvas);

        const tooltip = document.createElement('div');
        tooltip.id = 'digital-human-tooltip';
        tooltip.textContent = '拖动可移动 · 点击对话';
        tooltip.style.cssText = `
            position: absolute;
            top: -35px;
            left: 50%;
            transform: translateX(-50%);
            background: rgba(30, 60, 79, 0.9);
            color: white;
            padding: 6px 12px;
            border-radius: 15px;
            font-size: 12px;
            white-space: nowrap;
            opacity: 0;
            transition: opacity 0.3s;
            pointer-events: none;
        `;
        container.appendChild(tooltip);

        container.addEventListener('mouseenter', () => {
            tooltip.style.opacity = '1';
        });
        container.addEventListener('mouseleave', () => {
            tooltip.style.opacity = '0';
        });

        document.body.appendChild(container);

        // ========== 立刻绑定拖拽 + 点击事件 ==========
        let isDragging = false;
        let dragMoved = false;
        let startX = 0, startY = 0;
        let startLeft = 0, startBottom = 0;

        function updateDialogPosition() {
            const dialog = document.getElementById('chat-dialog');
            if (!dialog) return;
            const rect = container.getBoundingClientRect();
            // 优先放右边，空间不够放左边
            if (rect.right + 400 < window.innerWidth) {
                dialog.style.left = (rect.right + 10) + 'px';
            } else {
                dialog.style.left = (rect.left - 390) + 'px';
            }
            dialog.style.bottom = (window.innerHeight - rect.bottom + 10) + 'px';
        }

        function toggleChatDialog() {
            if (!window.ChatManager) return;
            if (window.ChatManager.dialogOpen) {
                window.ChatManager.closeChatDialog();
            } else {
                window.ChatManager.openChatDialog();
                updateDialogPosition();
                setTimeout(() => {
                    const btn = document.getElementById('close-chat');
                    if (btn) btn.onclick = (e) => { e.stopPropagation(); window.ChatManager.closeChatDialog(); };
                }, 20);
            }
        }

        function onDown(e) {
            if (e.button !== undefined && e.button !== 0) return;
            isDragging = true;
            dragMoved = false;
            const point = e.touches ? e.touches[0] : e;
            startX = point.clientX;
            startY = point.clientY;
            const rect = container.getBoundingClientRect();
            startLeft = rect.left;
            startBottom = window.innerHeight - rect.bottom;
            container.style.cursor = 'grabbing';

            document.addEventListener('mousemove', onMove);
            document.addEventListener('mouseup', onUp);
            document.addEventListener('touchmove', onMove, { passive: false });
            document.addEventListener('touchend', onUp);
        }

        function onMove(e) {
            if (!isDragging) return;
            if (e.cancelable) e.preventDefault();
            const point = e.touches ? e.touches[0] : e;
            const dx = point.clientX - startX;
            const dy = point.clientY - startY;

            if (Math.abs(dx) > 8 || Math.abs(dy) > 8) dragMoved = true;

            let newLeft = startLeft + dx;
            let newBottom = startBottom - dy;
            const maxLeft = window.innerWidth - container.offsetWidth;
            const maxBottom = window.innerHeight - container.offsetHeight;
            newLeft = Math.max(0, Math.min(newLeft, maxLeft));
            newBottom = Math.max(0, Math.min(newBottom, maxBottom));

            container.style.left = newLeft + 'px';
            container.style.bottom = newBottom + 'px';
            container.style.top = 'auto';
            container.style.right = 'auto';

            if (window.ChatManager && window.ChatManager.dialogOpen) updateDialogPosition();
        }

        function onUp() {
            if (!isDragging) return;
            isDragging = false;
            container.style.cursor = 'grab';
            document.removeEventListener('mousemove', onMove);
            document.removeEventListener('mouseup', onUp);
            document.removeEventListener('touchmove', onMove);
            document.removeEventListener('touchend', onUp);
            if (!dragMoved) toggleChatDialog();
        }

        container.addEventListener('mousedown', onDown);
        container.addEventListener('touchstart', onDown, { passive: true });
        container.style.cursor = 'grab';

        window.addEventListener('resize', () => {
            const rect = container.getBoundingClientRect();
            let left = rect.left;
            let bottom = window.innerHeight - rect.bottom;
            const maxLeft = window.innerWidth - container.offsetWidth;
            const maxBottom = window.innerHeight - container.offsetHeight;
            left = Math.max(0, Math.min(left, maxLeft));
            bottom = Math.max(0, Math.min(bottom, maxBottom));
            container.style.left = left + 'px';
            container.style.bottom = bottom + 'px';
            container.style.top = 'auto';
            container.style.right = 'auto';
            if (window.ChatManager && window.ChatManager.dialogOpen) updateDialogPosition();
        });
    }

    async function loadLive2DModel() {
        const canvas = document.getElementById('digital-human-canvas');

        // 1. 从后端获取当前激活的模型配置
        let modelName = 'kei_vowels_pro';
        try {
            const resp = await fetch('/api/digital-human/config');
            const result = await resp.json();
            if (result.code === 200 && result.data && result.data.avatarUrl) {
                modelName = result.data.avatarUrl;
                console.log('⚙️ 后台配置模型:', modelName);
            }
        } catch (e) {
            console.warn('⚠️ 获取后台配置失败，使用默认模型 kei_vowels_pro', e);
        }

        // 2. 模型配置映射：路径 + Widget 渲染参数
        //    调整 scale 和坐标确保数字人全身完整显示
        //    模型锚点通常在腰部, y 坐标靠近容器底部 = 人物全身展示
        const modelConfigs = {
            'kei_vowels_pro': {
                path: '/digital-human/models/kei_vowels_pro/kei_vowels_pro.model3.json',
                scale: 0.24,
                x: 160,
                y: 480,
                hasVowelParams: true,
                label: 'Kei（标准版）'
            },
            'hara_greeter_ja': {
                path: '/digital-human/models/hara_greeter_ja/runtime/haru_greeter_t05.model3.json',
                scale: 0.26,
                x: 160,
                y: 480,
                hasVowelParams: false,
                label: 'Haru（接待员）'
            },
            'Hans': {
                path: '/digital-human/models/Hans/runtime/natori_pro_t06.model3.json',
                scale: 0.24,
                x: 160,
                y: 480,
                hasVowelParams: false,
                label: 'Natori（管家）'
            }
        };

        const cfg = modelConfigs[modelName] || modelConfigs['kei_vowels_pro'];
        const modelUrl = encodeURI(cfg.path);
        console.log('📦 加载模型:', modelUrl);

        app = new PIXI.Application({
            view: canvas,
            width: CONFIG.canvasWidth,
            height: CONFIG.canvasHeight,
            transparent: true,
            backgroundAlpha: 0,
            autoStart: true,
            resolution: window.devicePixelRatio || 1
        });

        live2dModel = await PIXI.live2d.Live2DModel.from(modelUrl, {
            autoHitTest: true,
            autoFocus: true
        });

        app.stage.addChild(live2dModel);

        // 固定缩放和位置，确保完整显示
        live2dModel.scale.set(cfg.scale);
        live2dModel.x = cfg.x;
        live2dModel.y = cfg.y;

        live2dModel.interactive = false;
        live2dModel.buttonMode = false;

        if (window.Live2DManager) {
            window.Live2DManager.init(live2dModel);
            window.Live2DManager.randomBlink();
        }
    }

    function setupEventListeners() {
        const container = document.getElementById('digital-human-container');
        if (!container) return;

        let isDragging = false;
        let dragMoved = false;
        let startX = 0, startY = 0;
        let startLeft = 0, startBottom = 0;

        // 更新对话框位置（跟随数字人）
        function updateDialogPosition() {
            const dialog = document.getElementById('chat-dialog');
            if (!dialog) return;
            const rect = container.getBoundingClientRect();
            // 对话框显示在数字人右上方
            dialog.style.left = (rect.right + 10) + 'px';
            dialog.style.bottom = (window.innerHeight - rect.bottom + 10) + 'px';
        }

        // 切换对话框（统一使用 ChatManager.dialogOpen 作为状态源）
        function toggleChatDialog() {
            if (!window.ChatManager) return;

            if (window.ChatManager.dialogOpen) {
                window.ChatManager.closeChatDialog();
            } else {
                window.ChatManager.openChatDialog();
                updateDialogPosition();

                // 重新绑定关闭按钮，确保状态同步
                setTimeout(() => {
                    const closeBtn = document.getElementById('close-chat');
                    if (closeBtn) {
                        closeBtn.onclick = function(e) {
                            e.stopPropagation();
                            window.ChatManager.closeChatDialog();
                        };
                    }
                }, 30);

                // 打招呼语音
                setTimeout(() => {
                    if (window.VoiceInteraction) {
                        window.VoiceInteraction.speakWithLipSync('您好！我是灵山数字导游，有什么可以帮您的吗？');
                    }
                }, 300);
            }
        }

        // 开始拖拽
        function onDragStart(e) {
            // 只处理鼠标左键或触摸
            if (e.button !== undefined && e.button !== 0) return;

            isDragging = true;
            dragMoved = false;

            const point = e.touches ? e.touches[0] : e;
            startX = point.clientX;
            startY = point.clientY;

            const rect = container.getBoundingClientRect();
            startLeft = rect.left;
            startBottom = window.innerHeight - rect.bottom;

            container.style.transition = 'none';
            container.style.cursor = 'grabbing';

            document.addEventListener('mousemove', onDragMove);
            document.addEventListener('mouseup', onDragEnd);
            document.addEventListener('touchmove', onDragMove, { passive: false });
            document.addEventListener('touchend', onDragEnd);
        }

        // 拖拽中
        function onDragMove(e) {
            if (!isDragging) return;
            if (e.cancelable) e.preventDefault();

            const point = e.touches ? e.touches[0] : e;
            const dx = point.clientX - startX;
            const dy = point.clientY - startY;

            if (Math.abs(dx) > 8 || Math.abs(dy) > 8) {
                dragMoved = true;
            }

            let newLeft = startLeft + dx;
            let newBottom = startBottom - dy;

            // 限制在视口范围内
            const maxLeft = window.innerWidth - container.offsetWidth;
            const maxBottom = window.innerHeight - container.offsetHeight;
            newLeft = Math.max(0, Math.min(newLeft, maxLeft));
            newBottom = Math.max(0, Math.min(newBottom, maxBottom));

            container.style.left = newLeft + 'px';
            container.style.bottom = newBottom + 'px';

            // 对话框跟随移动
            if (window.ChatManager && window.ChatManager.dialogOpen) {
                updateDialogPosition();
            }
        }

        // 拖拽结束
        function onDragEnd(e) {
            if (!isDragging) return;
            isDragging = false;
            container.style.cursor = 'grab';

            document.removeEventListener('mousemove', onDragMove);
            document.removeEventListener('mouseup', onDragEnd);
            document.removeEventListener('touchmove', onDragMove);
            document.removeEventListener('touchend', onDragEnd);

            // 没有移动 → 视为点击，切换对话框
            if (!dragMoved) {
                toggleChatDialog();
            }
        }

        // 绑定事件到容器（canvas不会拦截冒泡）
        container.addEventListener('mousedown', onDragStart);
        container.addEventListener('touchstart', onDragStart, { passive: true });
        container.style.cursor = 'grab';

        // 窗口大小变化时重新限制位置
        window.addEventListener('resize', () => {
            const rect = container.getBoundingClientRect();
            let left = rect.left;
            let bottom = window.innerHeight - rect.bottom;
            const maxLeft = window.innerWidth - container.offsetWidth;
            const maxBottom = window.innerHeight - container.offsetHeight;
            left = Math.max(0, Math.min(left, maxLeft));
            bottom = Math.max(0, Math.min(bottom, maxBottom));
            container.style.left = left + 'px';
            container.style.bottom = bottom + 'px';
            if (window.ChatManager && window.ChatManager.dialogOpen) updateDialogPosition();
        });
    }

    function escapeHtml(text) {
        const div = document.createElement('div');
        div.textContent = text;
        return div.innerHTML;
    }

    function showErrorMessage(msg) {
        const div = document.createElement('div');
        div.style.cssText = 'position:fixed;left:10px;bottom:10px;background:#dc3545;color:white;padding:10px 15px;border-radius:5px;z-index:10000;';
        div.textContent = msg;
        document.body.appendChild(div);
        setTimeout(() => div.remove(), 5000);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initDigitalHuman);
    } else {
        initDigitalHuman();
    }
})();

