/**
 * image-character.js - 图片数字人模块
 * 用一张图片 + Canvas 动画模拟数字人，支持呼吸、眨眼、口型、头部微动
 */
(function() {
    'use strict';

    if (window.ImageCharacter) return;
    window.ImageCharacter = {};

    let canvas, ctx, img;
    let animFrameId = null;
    let config = {};
    let state = {
        isSpeaking: false,
        breathPhase: 0,
        blinkPhase: 0,
        isBlinking: false,
        blinkTimer: 0,
        headAngle: 0,
        targetHeadAngle: 0,
        mouthOpen: 0,
        targetMouthOpen: 0,
        lastTime: 0
    };

    const DEFAULTS = {
        mouthY: 0.82,
        eyeY: 0.28,
        mouthMaxW: 36,
        mouthMaxH: 18,
        mouthColor: 'rgba(200,80,80,0.85)',
        breathAmp: 2,
        breathFreq: 2.5,
        headMoveAmp: 1.5
    };

    /**
     * 初始化图片数字人
     * @param {string} canvasId - Canvas 元素 ID
     * @param {string} imageUrl - 图片 URL
     * @param {object} opts - 可选配置 { mouthY, eyeY, mouthColor, ... }
     */
    window.ImageCharacter.init = function(canvasId, imageUrl, opts) {
        canvas = document.getElementById(canvasId);
        if (!canvas) { console.error('Canvas not found:', canvasId); return; }
        ctx = canvas.getContext('2d');

        config = Object.assign({}, DEFAULTS, opts || {});
        state.lastTime = performance.now();

        img = new Image();
        img.crossOrigin = 'anonymous';
        img.onload = function() {
            console.log('✅ 数字人形象加载成功:', imageUrl);
            resizeCanvas();
            startLoop();
        };
        img.onerror = function() {
            console.error('❌ 数字人形象加载失败:', imageUrl);
            drawFallback();
        };
        img.src = imageUrl;
    };

    function resizeCanvas() {
        const parent = canvas.parentElement;
        const w = parent.clientWidth || 800;
        const h = parent.clientHeight || 600;
        canvas.width = w;
        canvas.height = h;
    }

    function startLoop() {
        if (animFrameId) cancelAnimationFrame(animFrameId);
        loop(performance.now());
    }

    function loop(now) {
        const dt = (now - state.lastTime) / 1000;
        state.lastTime = now;
        if (dt > 0.1) { animFrameId = requestAnimationFrame(loop); return; } // 防止切标签后跳帧

        update(dt);
        draw();
        animFrameId = requestAnimationFrame(loop);
    }

    function update(dt) {
        // 呼吸
        state.breathPhase += dt * config.breathFreq;

        // 眨眼
        state.blinkTimer += dt;
        if (!state.isBlinking && state.blinkTimer > 2.5 + Math.random() * 3) {
            state.isBlinking = true;
            state.blinkPhase = 0;
            state.blinkTimer = 0;
        }
        if (state.isBlinking) {
            state.blinkPhase += dt * 8;
            if (state.blinkPhase > 1) { state.isBlinking = false; state.blinkPhase = 0; }
        }

        // 头部微动（说话时）
        if (state.isSpeaking) {
            state.targetHeadAngle = (Math.random() - 0.5) * config.headMoveAmp * 2;
        } else {
            state.targetHeadAngle = 0;
        }
        state.headAngle += (state.targetHeadAngle - state.headAngle) * dt * 3;

        // 嘴部平滑
        state.mouthOpen += (state.targetMouthOpen - state.mouthOpen) * dt * 10;
        if (state.mouthOpen < 0.01) state.mouthOpen = 0;
    }

    function draw() {
        const w = canvas.width, h = canvas.height;
        ctx.clearRect(0, 0, w, h);

        ctx.save();

        // 呼吸浮动
        const breathOffset = Math.sin(state.breathPhase) * config.breathAmp;
        const breathScale = 1 + Math.sin(state.breathPhase) * 0.003;

        // 头部微动旋转
        const cx = w / 2, cy = h / 2;
        ctx.translate(cx, cy + breathOffset);
        ctx.rotate(state.headAngle * Math.PI / 180);
        ctx.scale(breathScale, breathScale);
        ctx.translate(-cx, -cy);

        // 绘制图片
        drawImageCover(w, h);

        // 嘴部
        if (state.mouthOpen > 0.05) {
            drawMouth(w, h);
        }

        // 眨眼
        if (state.isBlinking) {
            drawBlink(w, h);
        }

        ctx.restore();
    }

    function drawImageCover(w, h) {
        if (!img) return;
        const imgRatio = img.width / img.height;
        const cvRatio = w / h;
        let sx, sy, sw, sh;

        if (imgRatio > cvRatio) {
            sh = img.height;
            sw = sh * cvRatio;
            sx = (img.width - sw) / 2;
            sy = 0;
        } else {
            sw = img.width;
            sh = sw / cvRatio;
            sx = 0;
            sy = (img.height - sh) / 2;
        }
        ctx.drawImage(img, sx, sy, sw, sh, 0, 0, w, h);
    }

    function drawMouth(w, h) {
        const mx = w / 2;
        const my = h * config.mouthY;
        const open = state.mouthOpen;
        const mw = config.mouthMaxW * (0.6 + open * 0.4);
        const mh = config.mouthMaxH * open;

        ctx.save();
        ctx.shadowColor = 'rgba(0,0,0,0.15)';
        ctx.shadowBlur = 6;
        ctx.shadowOffsetY = 2;

        // 嘴巴外轮廓
        ctx.beginPath();
        ctx.ellipse(mx, my, mw / 2, mh / 2, 0, 0, Math.PI * 2);
        ctx.fillStyle = config.mouthColor;
        ctx.fill();

        // 嘴巴内部（暗色，增加立体感）
        if (open > 0.3) {
            ctx.beginPath();
            ctx.ellipse(mx, my + 1, mw * 0.35, mh * 0.35, 0, 0, Math.PI * 2);
            ctx.fillStyle = 'rgba(80,20,20,0.5)';
            ctx.fill();
        }
        ctx.restore();
    }

    function drawBlink(w, h) {
        const blinkProgress = state.blinkPhase < 0.5 ? state.blinkPhase * 2 : (1 - state.blinkPhase) * 2;
        const eyeH = h * 0.04 * blinkProgress;
        const eyeY = h * config.eyeY;
        const eyeW = w * 0.12;

        ctx.save();
        ctx.fillStyle = 'rgba(0,0,0,' + (0.6 * blinkProgress) + ')';

        // 左眼
        ctx.beginPath();
        ctx.ellipse(w / 2 - eyeW * 0.55, eyeY, eyeW / 2, eyeH / 2, 0, 0, Math.PI * 2);
        ctx.fill();

        // 右眼
        ctx.beginPath();
        ctx.ellipse(w / 2 + eyeW * 0.55, eyeY, eyeW / 2, eyeH / 2, 0, 0, Math.PI * 2);
        ctx.fill();

        ctx.restore();
    }

    function drawFallback() {
        ctx.fillStyle = '#1e3c4f';
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        ctx.fillStyle = '#ffffff';
        ctx.font = '20px sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText('🤖 数字人形象加载失败', canvas.width / 2, canvas.height / 2);
    }

    /** 设置说话状态 */
    window.ImageCharacter.setSpeaking = function(speaking) {
        state.isSpeaking = speaking;
        if (!speaking) {
            state.targetMouthOpen = 0;
            state.headAngle = 0;
        }
    };

    /** 根据音频振幅设置嘴型 (0-1) */
    window.ImageCharacter.updateMouthByAmplitude = function(amplitude) {
        state.targetMouthOpen = Math.min(1, Math.max(0, amplitude * 1.2));
    };

    /** 窗口尺寸变化时调整 */
    window.ImageCharacter.resize = function() {
        if (canvas) resizeCanvas();
    };

    /** 清理销毁 */
    window.ImageCharacter.destroy = function() {
        if (animFrameId) cancelAnimationFrame(animFrameId);
        animFrameId = null;
        canvas = null;
        ctx = null;
        img = null;
    };

})();
