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
        canvasWidth: 200,
        canvasHeight: 300,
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
            setupEventListeners();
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
            z-index: ${CONFIG.zIndex}; pointer-events: auto;
        `;

        const canvas = document.createElement('canvas');
        canvas.id = 'digital-human-canvas';
        canvas.style.cssText = 'width:100%;height:100%;cursor:pointer;';
        container.appendChild(canvas);

        const tooltip = document.createElement('div');
        tooltip.id = 'digital-human-tooltip';
        tooltip.textContent = '点击与我对话';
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
    }

    async function loadLive2DModel() {
        const canvas = document.getElementById('digital-human-canvas');

        app = new PIXI.Application({
            view: canvas,
            width: CONFIG.canvasWidth,
            height: CONFIG.canvasHeight,
            transparent: true,
            backgroundAlpha: 0,
            autoStart: true,
            resolution: window.devicePixelRatio || 1
        });

        const modelUrl = '/digital-human/models/kei_vowels_pro/kei_vowels_pro.model3.json';
        console.log('加载模型:', modelUrl);

        live2dModel = await PIXI.live2d.Live2DModel.from(modelUrl, {
            autoHitTest: false,
            autoFocus: true
        });

        app.stage.addChild(live2dModel);
        live2dModel.scale.set(0.15);
        live2dModel.x = 25;
        live2dModel.y = 160;
        live2dModel.interactive = true;
        live2dModel.buttonMode = true;

        if (window.Live2DManager) {
            window.Live2DManager.init(live2dModel);
            window.Live2DManager.randomBlink();
        }
    }

    function setupEventListeners() {
        if (live2dModel) {
            live2dModel.on('pointerdown', () => {
                if (!chatDialogOpen && window.ChatManager) {
                    window.ChatManager.openChatDialog();

                    setTimeout(() => {
                        if (window.VoiceInteraction) {
                            window.VoiceInteraction.speakWithLipSync('您好！我是灵山数字导游，有什么可以帮您的吗？');
                        }
                    }, 500);
                }
            });
        }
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

