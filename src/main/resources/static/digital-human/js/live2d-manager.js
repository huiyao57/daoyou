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
            this._retryFindParams(0);
            console.log('✅ Live2D 口型管理器初始化完成');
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
                this.findMouthParams();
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

            const coreModel = this.model.internalModel.coreModel;
            if (!coreModel) return;

            // Cubism SDK 5.0 API: 使用 getParameterCount + getParameterId(i)
            // 注意: getParameterIds() 在 SDK 5 中不存在!
            if (typeof coreModel.getParameterCount === 'function') {
                const paramCount = coreModel.getParameterCount();
                console.log('✅ 参数总数:', paramCount);

                for (let i = 0; i < paramCount; i++) {
                    const id = coreModel.getParameterId(i);

                    // 找嘴部开合参数
                    if (id.includes('MouthOpenY') || id.includes('mouth_open')) {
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
                }

                if (!this.mouthParamId) {
                    console.warn('❌ 未找到 ParamMouthOpenY (遍历了 ' + paramCount + ' 个参数)');
                }
                console.log('✅ 元音参数:', this.vowelParamIds);

            } else {
                console.warn('❌ coreModel.getParameterCount 不是函数, 无法查找口型参数');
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

            // Cubism SDK 5.0: 遍历参数找 EyeLOpen / EyeROpen
            const paramCount = coreModel.getParameterCount();
            let eyeL = null, eyeR = null;

            for (let i = 0; i < paramCount; i++) {
                const id = coreModel.getParameterId(i);
                if (id.includes('EyeLOpen')) eyeL = id;
                if (id.includes('EyeROpen')) eyeR = id;
            }

            if (eyeL) {
                coreModel.setParameterValueById(eyeL, 0);
                setTimeout(() => coreModel.setParameterValueById(eyeL, 1), 150);
            }
            if (eyeR) {
                coreModel.setParameterValueById(eyeR, 0);
                setTimeout(() => coreModel.setParameterValueById(eyeR, 1), 150);
            }
        },

        /**
         * 调试: 输出模型内部结构 (浏览器控制台输入 Live2DManager.debug())
         */
        debug: function() {
            console.group('🔍 Live2DManager 调试信息');
            console.log('model:', !!this.model);
            console.log('mouthParamId:', this.mouthParamId);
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
            }
            console.log('vowelParamIds:', this.vowelParamIds);
            console.groupEnd();
        }
    };
})();
