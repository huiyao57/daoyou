/**
 * live2d-manager.js - Live2D 口型管理器
 * 支持 ParamMouthOpenY + 元音参数 (ParamA/I/U/E/O) 混合驱动
 */
(function() {
    'use strict';

    window.Live2DManager = {
        model: null,
        mouthParamId: null,
        currentMouthY: 0,
        animationFrame: null,

        // 元音参数 ID
        vowelParamIds: {
            a: null, i: null, u: null, e: null, o: null
        },
        _lastVowel: null,

        init: function(live2dModel) {
            this.model = live2dModel;
            try {
                this._retryFindParams(0);
                console.log('✅ Live2D 口型管理器初始化完成');
            } catch (e) {
                console.warn('❌ Live2D 口型管理器初始化异常(已安全忽略):', e);
            }
        },

        _retryFindParams: function(attempt) {
            if (attempt > 20) {
                console.warn('❌ 重试20次仍未获取到 coreModel');
                // 输出模型结构帮助调试
                if (this.model) {
                    const keys = Object.keys(this.model).filter(k =>
                        k.includes('model') || k.includes('Model') ||
                        k.includes('internal') || k.includes('Internal') ||
                        k.includes('core') || k.includes('Core')
                    );
                    console.warn('🔍 model 上可用的相关属性:', keys);
                    if (this.model.internalModel) {
                        console.warn('  internalModel 存在, 其键:',
                            Object.keys(this.model.internalModel));
                    }
                    if (this.model.model) {
                        console.warn('  model.model 存在', !!this.model.model);
                    }
                }
                return;
            }
            if (this.model && this.model.internalModel && this.model.internalModel.coreModel) {
                const coreModel = this.model.internalModel.coreModel;
                console.log('第' + (attempt + 1) + '次重试成功，coreModel 已就绪');
                console.log('getParameterCount:', typeof coreModel.getParameterCount === 'function' ? '✅ 存在' : '❌ 不存在');
                console.log('setParameterValueById:', typeof coreModel.setParameterValueById === 'function' ? '✅ 存在' : '❌ 不存在');

                // 安全查找口型参数 (用 try-catch 保护)
                try {
                    this.findMouthParams();
                } catch (e) {
                    console.warn('❌ findMouthParams 异常(已捕获):', e);
                }
            } else {
                if (attempt === 0 || attempt === 5 || attempt === 10) {
                    console.log('等待 coreModel 就绪... 尝试 #' + (attempt + 1),
                        'model:', !!this.model,
                        'internalModel:', !!(this.model && this.model.internalModel),
                        'coreModel:', !!(this.model && this.model.internalModel && this.model.internalModel.coreModel));
                }
                setTimeout(() => this._retryFindParams(attempt + 1), 200);
            }
        },

        findMouthParams: function() {
            if (!this.model || !this.model.internalModel) {
                console.warn('Live2D 模型未加载');
                return;
            }

            const internalModel = this.model.internalModel;
            const coreModel = internalModel.coreModel;
            if (!coreModel) return;

            try {
                // 策略 1: 尝试从 internalModel (CubismModel 框架层) 获取参数 ID
                if (this._findParamsViaInternalModel(internalModel, coreModel)) return;

                // 策略 2: 尝试从 coreModel 的内部数组获取
                if (this._findParamsViaCoreModel(coreModel)) return;

                // 策略 3: 通过已知参数名直接查找 (setParameterValueById 已验证可用)
                console.log('尝试通过已知参数名查找...');
                this._tryKnownParamIds(coreModel);

                console.log('✅ 元音参数:', this.vowelParamIds);
            } catch (e) {
                console.warn('❌ findMouthParams 异常(已安全忽略):', e);
            }
        },

        /**
         * 策略 1: 通过 CubismModel 框架层 API 获取参数
         * Cubism SDK 4/5 JS Framework 提供 getParamID(index) 方法
         */
        _findParamsViaInternalModel: function(internalModel, coreModel) {
            try {
                const paramCount = coreModel.getParameterCount();

                // 尝试 internalModel.getParamID(i) — CubismModel 框架方法
                if (typeof internalModel.getParamID === 'function') {
                    console.log('✅ 使用 internalModel.getParamID(i) 遍历参数');
                    for (let i = 0; i < paramCount; i++) {
                        const id = internalModel.getParamID(i);
                        if (!id) continue;
                        this._checkParamId(id);
                    }
                    return this.mouthParamId !== null;
                }

                // 尝试 internalModel._parameterIds 数组
                if (internalModel._parameterIds && Array.isArray(internalModel._parameterIds)) {
                    console.log('✅ 使用 internalModel._parameterIds 数组');
                    internalModel._parameterIds.forEach((id) => {
                        if (id) this._checkParamId(id);
                    });
                    return this.mouthParamId !== null;
                }

                return false;
            } catch (e) {
                console.warn('_findParamsViaInternalModel 失败:', e);
                return false;
            }
        },

        /**
         * 策略 2: 通过 CoreModel 内部属性获取参数
         */
        _findParamsViaCoreModel: function(coreModel) {
            try {
                const paramCount = coreModel.getParameterCount();

                // 尝试 coreModel._parameterIds (Cubism Core JS 绑定的内部数组)
                if (coreModel._parameterIds) {
                    const ids = coreModel._parameterIds;
                    console.log('✅ 使用 coreModel._parameterIds, 类型:', typeof ids, '长度:', ids.length || '?');
                    if (Array.isArray(ids)) {
                        ids.forEach((id) => { if (id) this._checkParamId(id); });
                        return this.mouthParamId !== null;
                    }
                    // 可能是对象/映射
                    for (const key in ids) {
                        const id = ids[key];
                        if (typeof id === 'string') this._checkParamId(id);
                    }
                    return this.mouthParamId !== null;
                }

                return false;
            } catch (e) {
                console.warn('_findParamsViaCoreModel 失败:', e);
                return false;
            }
        },

        /**
         * 策略 3: 通过已知参数 ID 字符串直接查询索引
         * 对于已知参数名, 可用 getParameterIndex(id) 确认存在
         */
        _tryKnownParamIds: function(coreModel) {
            // 已知的口型参数 ID
            const mouthIds = ['ParamMouthOpenY', 'MouthOpenY', 'mouth_open', 'MouthOpen'];
            for (const id of mouthIds) {
                try {
                    const idx = coreModel.getParameterIndex(id);
                    if (idx >= 0) {
                        this.mouthParamId = id;
                        console.log('✅ 通过已知ID找到口型参数:', id, 'index:', idx);
                        break;
                    }
                } catch (e) { /* 参数不存在 */ }
            }

            // 已知的元音参数 ID
            const vowelChecks = { a: 'ParamA', i: 'ParamI', u: 'ParamU', e: 'ParamE', o: 'ParamO' };
            for (const [key, id] of Object.entries(vowelChecks)) {
                try {
                    const idx = coreModel.getParameterIndex(id);
                    if (idx >= 0) {
                        this.vowelParamIds[key] = id;
                        console.log('✅ 找到元音参数:', id, 'index:', idx);
                    }
                } catch (e) { /* 参数不存在 */ }
            }
        },

        /** 检查单个参数 ID 是否为口型或元音参数 */
        _checkParamId: function(id) {
            if (!id) return;
            // 找嘴部开合参数
            if (id.includes('MouthOpenY') || id.includes('mouth_open') || id.includes('MouthOpen')) {
                this.mouthParamId = id;
                console.log('✅ 找到口型参数:', this.mouthParamId);
            }
            // 找元音参数
            switch(id) {
                case 'ParamA': this.vowelParamIds.a = id; break;
                case 'ParamI': this.vowelParamIds.i = id; break;
                case 'ParamU': this.vowelParamIds.u = id; break;
                case 'ParamE': this.vowelParamIds.e = id; break;
                case 'ParamO': this.vowelParamIds.o = id; break;
            }
        },

        /** 设置说话状态（true=张嘴，false=闭嘴） */
        setMouthOpen: function(isOpen) {
            if (!this.model) return;
            if (isOpen) {
                this.animateMouth(0.6);
            } else {
                this._clearVowels();
                this.animateMouth(0);
            }
        },

        /** 根据字符调整嘴型 */
        updateMouthShape: function(intensity) {
            if (!this.model) return;
            const targetValue = Math.min(1, intensity * 0.9);
            this.animateMouth(targetValue);
        },

        /** 根据字符+强度同步更新元音和嘴部 */
        updateMouthWithChar: function(char, intensity) {
            if (!this.model) return;
            const vowel = this._detectVowel(char);
            if (vowel && vowel !== this._lastVowel) {
                this._clearVowels();
                if (this.vowelParamIds[vowel]) {
                    this._setParam(this.vowelParamIds[vowel], 1);
                }
                this._lastVowel = vowel;
            }
            const targetValue = Math.min(1, intensity * 0.9);
            this.animateMouth(targetValue);
        },

        _detectVowel: function(char) {
            if (!char) return null;
            const c = char.toLowerCase();
            if ('ae'.includes(c)) return 'a';
            if (c === 'i') return 'i';
            if (c === 'u') return 'u';
            if (c === 'o') return 'o';
            // 中文元音
            if ('啊阿爱唉安按奥'.includes(c)) return 'a';
            if ('额呃诶恩'.includes(c)) return 'e';
            if ('一以意因'.includes(c)) return 'i';
            if ('五不主出'.includes(c)) return 'u';
            if ('喔哦噢'.includes(c)) return 'o';
            return null;
        },

        _clearVowels: function() {
            Object.values(this.vowelParamIds).forEach(id => {
                if (id) this._setParam(id, 0);
            });
            this._lastVowel = null;
        },

        _setParam: function(paramId, value) {
            if (!this.model || !this.model.internalModel) return;
            const coreModel = this.model.internalModel.coreModel;
            if (coreModel) {
                try {
                    coreModel.setParameterValueById(paramId, value);
                } catch (e) {
                    // ignore
                }
            }
        },

        animateMouth: function(targetValue) {
            const smoothStep = 0.35;
            const self = this;

            function update() {
                const diff = targetValue - self.currentMouthY;
                if (Math.abs(diff) < 0.01) {
                    self.currentMouthY = targetValue;
                    self._applyMouth(targetValue);
                    return;
                }
                self.currentMouthY += diff * smoothStep;
                self._applyMouth(self.currentMouthY);
                self.animationFrame = requestAnimationFrame(update);
            }

            if (this.animationFrame) cancelAnimationFrame(this.animationFrame);
            update();
        },

        _applyMouth: function(value) {
            if (this.mouthParamId) this._setParam(this.mouthParamId, value);
        },

        // ============================================================
        // RMS 音频分析 → 口型驱动 (Web Audio API 实时链路)
        // ============================================================

        /** RMS 分析器引用 */
        _rmsAnalyser: null,
        /** RMS 动画帧句柄 */
        _rmsAnimFrame: null,
        /** 当前帧原始 RMS 值 */
        _rmsRaw: 0,
        /** 平滑后的 RMS 值 (attack/release 滤波) */
        _rmsSmoothed: 0,
        /** 连续静音帧计数 (用于自动检测音频结束) */
        _rmsSilenceFrames: 0,

        /**
         * 启动基于 RMS 的口型同步
         * @param {AnalyserNode} analyserNode - Web Audio API 的 AnalyserNode 实例
         * @param {Object} [options] - 可选参数
         * @param {number} [options.attack=0.18] - 音量上升响应速度 (0~1, 越大越快)
         * @param {number} [options.release=0.30] - 音量下降响应速度 (0~1, 越大越快)
         * @param {number} [options.sensitivity=2.2] - RMS→口型映射倍数
         * @param {number} [options.minRms=0.015] - 最小 RMS 阈值 (低于此视为静音)
         */
        startRmsLipSync: function(analyserNode, options) {
            if (!this.model || !analyserNode) {
                console.warn('❌ startRmsLipSync: 模型或 AnalyserNode 为空');
                return;
            }

            // 停止旧的动画循环
            this.stopRmsLipSync();

            this._rmsAnalyser = analyserNode;
            this._rmsRaw = 0;
            this._rmsSmoothed = 0;
            this._rmsSilenceFrames = 0;

            const attack = (options && options.attack) || 0.18;
            const release = (options && options.release) || 0.30;
            const sensitivity = (options && options.sensitivity) || 2.2;
            const minRms = (options && options.minRms) || 0.015;

            // 清除元音参数，用纯 RMS 驱动
            this._clearVowels();
            if (this.mouthParamId) {
                this._setParam(this.mouthParamId, 0);
                this.currentMouthY = 0;
            }

            console.log('🎤 RMS 口型同步已启动, sensitivity=' + sensitivity);

            const self = this;

            function rmsLoop() {
                if (!self._rmsAnalyser) {
                    return; // 已停止
                }

                // 1. 从 AnalyserNode 读取时域数据计算 RMS
                const rms = self._readRms(self._rmsAnalyser);
                self._rmsRaw = rms;

                // 2. 静音检测
                if (rms < minRms) {
                    self._rmsSilenceFrames++;
                } else {
                    self._rmsSilenceFrames = 0;
                }

                // 3. Attack/Release 包络平滑
                //    音量上升时快速跟踪 (attack)，下降时缓慢释放 (release)
                //    模拟真实口型: 张嘴快、闭嘴慢
                const speed = rms > self._rmsSmoothed ? attack : release;
                self._rmsSmoothed += (rms - self._rmsSmoothed) * speed;

                // 4. 映射 RMS → 口型开合度 (0~1)
                //    使用平方根曲线让小音量有更明显的张嘴幅度
                let mouthValue = Math.pow(self._rmsSmoothed * sensitivity, 0.7);
                mouthValue = Math.min(1, Math.max(0, mouthValue));

                // 5. 应用口型参数
                if (self.mouthParamId) {
                    self._setParam(self.mouthParamId, mouthValue);
                }
                self.currentMouthY = mouthValue;

                // 6. 持续驱动动画帧
                self._rmsAnimFrame = requestAnimationFrame(rmsLoop);
            }

            // 启动循环
            this._rmsAnimFrame = requestAnimationFrame(rmsLoop);
        },

        /**
         * 停止 RMS 口型同步
         */
        stopRmsLipSync: function() {
            if (this._rmsAnimFrame) {
                cancelAnimationFrame(this._rmsAnimFrame);
                this._rmsAnimFrame = null;
            }
            this._rmsAnalyser = null;
            this._rmsSmoothed = 0;
            this._rmsRaw = 0;
            this._rmsSilenceFrames = 0;

            // 闭合嘴巴
            if (this.mouthParamId) {
                this._setParam(this.mouthParamId, 0);
            }
            this.currentMouthY = 0;
        },

        /**
         * 从 AnalyserNode 读取 RMS (均方根) 值
         * @param {AnalyserNode} analyserNode
         * @returns {number} RMS 值 (0~1, 静音 ≈ 0.01~0.02)
         */
        _readRms: function(analyserNode) {
            if (!analyserNode) return 0;

            try {
                const bufferLength = analyserNode.fftSize;
                const data = new Uint8Array(bufferLength);
                analyserNode.getByteTimeDomainData(data);

                let sumSquares = 0;
                for (let i = 0; i < bufferLength; i++) {
                    // 128 = 静音基线, 转换为 -1~1 范围
                    const normalized = (data[i] - 128) / 128;
                    sumSquares += normalized * normalized;
                }

                return Math.sqrt(sumSquares / bufferLength);
            } catch (e) {
                console.warn('_readRms 读取失败:', e);
                return 0;
            }
        },

        randomBlink: function() {
            if (!this.model) return;
            const interval = 2000 + Math.random() * 3000;
            setTimeout(() => {
                this.performBlink();
                this.randomBlink();
            }, interval);
        },

        performBlink: function() {
            if (!this.model || !this.model.internalModel) return;
            const coreModel = this.model.internalModel.coreModel;
            if (!coreModel || typeof coreModel.getParameterCount !== 'function') return;

            try {
                // 查找眼晴参数: EyeLOpen / EyeROpen
                let eyeL = null, eyeR = null;

                // 方法 1: 遍历 internalModel._parameterIds 或 internalModel.getParamID
                const internalModel = this.model.internalModel;
                const paramCount = coreModel.getParameterCount();

                for (let i = 0; i < paramCount; i++) {
                    let id = null;
                    if (typeof internalModel.getParamID === 'function') {
                        id = internalModel.getParamID(i);
                    } else if (coreModel._parameterIds && coreModel._parameterIds[i]) {
                        id = coreModel._parameterIds[i];
                    } else {
                        try {
                            id = coreModel.getParameterId(i);
                        } catch(e) {}
                    }
                    if (!id) continue;
                    if (id.includes('EyeLOpen')) eyeL = id;
                    if (id.includes('EyeROpen')) eyeR = id;
                }

                // 方法 2: 尝试已知 ID
                if (!eyeL) {
                    try {
                        const idx = coreModel.getParameterIndex('ParamEyeLOpen');
                        if (idx >= 0) eyeL = 'ParamEyeLOpen';
                    } catch(e) {}
                }
                if (!eyeR) {
                    try {
                        const idx = coreModel.getParameterIndex('ParamEyeROpen');
                        if (idx >= 0) eyeR = 'ParamEyeROpen';
                    } catch(e) {}
                }

                if (eyeL) {
                    coreModel.setParameterValueById(eyeL, 0);
                    setTimeout(() => coreModel.setParameterValueById(eyeL, 1), 150);
                }
                if (eyeR) {
                    coreModel.setParameterValueById(eyeR, 0);
                    setTimeout(() => coreModel.setParameterValueById(eyeR, 1), 150);
                }
            } catch (e) {
                console.warn('❌ performBlink 异常:', e);
            }
        },

        /**
         * 调试: 输出模型内部结构 (浏览器控制台输入 Live2DManager.debug())
         */
        debug: function() {
            console.group('🔍 Live2DManager 调试信息');
            console.log('model:', !!this.model);
            console.log('mouthParamId:', this.mouthParamId);
            console.log('vowelParamIds:', this.vowelParamIds);
            if (this.model) {
                const modelKeys = Object.keys(this.model);
                console.log('model 属性:', modelKeys);
                // 尝试常见的内部模型属性
                ['internalModel', 'model', 'cubismModel', '_model',
                 'coreModel', 'userModel', 'live2dModel', 'motionSyncManager'
                ].forEach(key => {
                    if (this.model[key]) {
                        const subKeys = Object.keys(this.model[key]);
                        console.log('  model.' + key + ':', typeof this.model[key],
                            subKeys.length > 0 ? 'keys: ' + subKeys.join(', ') : '');
                    }
                });
                // speak 方法
                console.log('model.speak:', typeof this.model.speak === 'function');
                console.log('model.stopSpeaking:', typeof this.model.stopSpeaking === 'function');

                // 深入 coreModel API 检查
                if (this.model.internalModel) {
                    const im = this.model.internalModel;
                    console.group('internalModel (CubismModel) API:');
                    const imMethods = Object.getOwnPropertyNames(Object.getPrototypeOf(im))
                        .filter(k => typeof im[k] === 'function')
                        .sort();
                    console.log('methods:', imMethods);
                    console.log('_parameterIds:', im._parameterIds);
                    if (im.coreModel) {
                        const cm = im.coreModel;
                        console.group('coreModel (Core) API:');
                        // 获取 Wrapper/Proxy 上的方法
                        const cmMethods = Object.getOwnPropertyNames(Object.getPrototypeOf(cm))
                            .filter(k => typeof cm[k] === 'function')
                            .sort();
                        console.log('prototype methods:', cmMethods);
                        // 获取自有属性
                        const cmOwn = Object.getOwnPropertyNames(cm)
                            .filter(k => !k.startsWith('_'))
                            .sort();
                        console.log('own keys:', cmOwn);
                        console.log('_parameterIds:', cm._parameterIds);
                        // 测试已知 API
                        console.log('getParameterCount:', typeof cm.getParameterCount);
                        console.log('getParameterIndex:', typeof cm.getParameterIndex);
                        console.log('getParameterId:', typeof cm.getParameterId);
                        console.log('setParameterValueById:', typeof cm.setParameterValueById);
                        // 遍历参数名称
                        try {
                            const count = cm.getParameterCount();
                            console.log('参数总数:', count);
                            for (let i = 0; i < Math.min(count, 50); i++) {
                                let id = null;
                                // 尝试各种方法
                                if (typeof im.getParamID === 'function') {
                                    id = im.getParamID(i);
                                } else if (cm._parameterIds && cm._parameterIds[i]) {
                                    id = cm._parameterIds[i];
                                }
                                if (id) {
                                    console.log('  参数[' + i + ']:', id, '=', cm.getParameterValueByIndex(i));
                                } else {
                                    console.log('  参数[' + i + ']: (无法获取ID) value=', cm.getParameterValueByIndex(i));
                                }
                            }
                        } catch(e) {
                            console.warn('遍历参数失败:', e);
                        }
                        console.groupEnd();
                    }
                    console.groupEnd();
                }
            }
            console.groupEnd();
        }
    };
})();
