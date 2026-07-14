// src/main/resources/static/digital-human/js/voice-interaction.js

(function() {
    'use strict';

    window.VoiceInteraction = {
        recognition: null,
        isListening: false,
        isSpeaking: false,
        audioContext: null,
        analyser: null,

        init: function() {
            this.initSpeechRecognition();
            this.initAudioContext();
        },

        initSpeechRecognition: function() {
            if ('webkitSpeechRecognition' in window || 'SpeechRecognition' in window) {
                const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
                this.recognition = new SpeechRecognition();
                this.recognition.lang = 'zh-CN';
                this.recognition.continuous = false;
                this.recognition.interimResults = true;
                this.recognition.maxAlternatives = 1;

                this.recognition.onresult = (event) => {
                    let finalTranscript = '';
                    let interimTranscript = '';

                    for (let i = event.resultIndex; i < event.results.length; i++) {
                        const transcript = event.results[i][0].transcript;
                        if (event.results[i].isFinal) {
                            finalTranscript += transcript;
                        } else {
                            interimTranscript += transcript;
                        }
                    }

                    if (finalTranscript) {
                        console.log('识别结果:', finalTranscript);
                        this.handleUserInput(finalTranscript);
                    }
                };

                this.recognition.onerror = (event) => {
                    console.error('语音识别错误:', event.error);
                    this.isListening = false;
                    this.onListeningChange(false);
                };

                this.recognition.onend = () => {
                    this.isListening = false;
                    this.onListeningChange(false);
                };
            } else {
                console.warn('浏览器不支持语音识别');
            }
        },

        initAudioContext: function() {
            try {
                this.audioContext = new (window.AudioContext || window.webkitAudioContext)();
                this.analyser = this.audioContext.createAnalyser();
                this.analyser.fftSize = 256;
            } catch (e) {
                console.warn('无法初始化音频上下文:', e);
            }
        },

        startListening: function() {
            if (!this.recognition) {
                alert('您的浏览器不支持语音识别功能');
                return;
            }

            if (this.isSpeaking) {
                speechSynthesis.cancel();
                this.isSpeaking = false;
            }

            try {
                this.recognition.start();
                this.isListening = true;
                this.onListeningChange(true);
            } catch (e) {
                console.error('启动语音识别失败:', e);
            }
        },

        stopListening: function() {
            if (this.recognition && this.isListening) {
                this.recognition.stop();
            }
        },

        handleUserInput: async function(text) {
            console.log('处理用户输入:', text);

            if (window.ChatManager && typeof window.ChatManager.addMessage === 'function') {
                window.ChatManager.addMessage('user', text);
            }

            await this.processAIResponse(text);
        },

        processAIResponse: async function(userQuestion) {
            try {
                const response = await fetch('/api/chat', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ question: userQuestion })
                });

                const data = await response.json();
                const answer = data.answer || '抱歉，我暂时无法回答这个问题。';

                if (window.ChatManager && typeof window.ChatManager.addMessage === 'function') {
                    window.ChatManager.addMessage('ai', answer);
                }

                this.speakWithLipSync(answer);

            } catch (error) {
                console.error('获取AI回复失败:', error);
                if (window.ChatManager) {
                    window.ChatManager.addMessage('ai', '网络错误，请稍后重试。');
                }
            }
        },

        /** 语音列表是否已加载 */
        _voicesLoaded: false,

        /** 获取最佳中文语音 (优先 Edge 微软神经网络语音) */
        _getBestChineseVoice: function() {
            const voices = speechSynthesis.getVoices();
            // 1. Microsoft Xiaoxiao (Edge 内置, 效果最好)
            let v = voices.find(v =>
                v.lang.startsWith('zh') && v.name.toLowerCase().includes('xiaoxiao')
            );
            // 2. 其他 Microsoft 中文语音
            if (!v) v = voices.find(v =>
                v.lang.startsWith('zh') && v.name.toLowerCase().includes('microsoft')
            );
            // 3. 任何中文语音
            if (!v) v = voices.find(v => v.lang.startsWith('zh'));
            return v;
        },

        /**
         * =============================================================
         *  前端全自动 TTS + 口型同步 (无需后端)
         *
         *  使用 Web Speech API, 在 Edge 中自动调用微软神经网络语音
         *  逐字符驱动 Live2D 口型参数 (ParamMouthOpenY + ParamA/I/U/E/O)
         *
         *  链路:
         *    text → SpeechSynthesis + 最佳中文语音
         *    → onboundary 检测元音/辅音 → Live2D 口型同步
         *    → onend 闭合嘴巴
         * =============================================================
         */
        speakWithLipSync: async function(text) {
            // 停止正在播放的语音
            if (this.isSpeaking) {
                speechSynthesis.cancel();
                if (window.Live2DManager) {
                    window.Live2DManager.setMouthOpen(false);
                }
            }

            if (!('speechSynthesis' in window)) {
                console.warn('[VoiceInteraction] 浏览器不支持语音合成');
                return;
            }

            // 等待语音列表加载
            if (!this._voicesLoaded) {
                await new Promise((resolve) => {
                    if (speechSynthesis.getVoices().length > 0) {
                        this._voicesLoaded = true;
                        resolve();
                    } else {
                        speechSynthesis.onvoiceschanged = () => {
                            this._voicesLoaded = true;
                            resolve();
                        };
                    }
                });
            }

            const selectedVoice = this._getBestChineseVoice();
            console.log('[VoiceInteraction] 🔊 语音合成: voice=' +
                (selectedVoice ? selectedVoice.name : '默认'));

            speechSynthesis.cancel();

            const self = this;

            setTimeout(() => {
                try {
                    self.isSpeaking = true;
                    const utterance = new SpeechSynthesisUtterance(text);
                    utterance.lang = 'zh-CN';
                    utterance.rate = 1.05;
                    utterance.pitch = 1;
                    utterance.volume = 1;
                    if (selectedVoice) utterance.voice = selectedVoice;

                    utterance.onstart = () => {
                        console.log('[VoiceInteraction] 🔊 SpeechSynthesis 开始');
                        if (window.Live2DManager) {
                            window.Live2DManager.setMouthOpen(true);
                        }
                    };

                    utterance.onboundary = (event) => {
                        if (event.name === 'word' || event.name === 'sentence') {
                            const char = text[event.charIndex] || '';
                            const intensity = self._calcCharIntensity(char);
                            if (window.Live2DManager) {
                                window.Live2DManager.updateMouthWithChar(char, intensity);
                            }
                        }
                    };

                    utterance.onend = () => {
                        console.log('[VoiceInteraction] 🔇 语音播放完成');
                        self.isSpeaking = false;
                        if (window.Live2DManager) {
                            window.Live2DManager.setMouthOpen(false);
                        }
                    };

                    utterance.onerror = (event) => {
                        if (event.error !== 'interrupted') {
                            console.error('[VoiceInteraction] SpeechSynthesis 错误:', event.error);
                        }
                        self.isSpeaking = false;
                        if (window.Live2DManager) {
                            window.Live2DManager.setMouthOpen(false);
                        }
                    };

                    speechSynthesis.speak(utterance);
                } catch (e) {
                    console.error('[VoiceInteraction] SpeechSynthesis 失败:', e);
                    self.isSpeaking = false;
                    if (window.Live2DManager) {
                        window.Live2DManager.setMouthOpen(false);
                    }
                }
            }, 100);
        },

        /**
         * 基于字符的嘴型强度估算
         */
        _calcCharIntensity: function(char) {
            const vowels = ['a', 'e', 'i', 'o', 'u', 'ü', '啊', '哦', '呃', '咦', '呜',
                           '阿', '爱', '安', '恩', '一', '五', '主', '出', '喔'];
            const lowerChar = char.toLowerCase();
            if (vowels.some(v => lowerChar.includes(v))) {
                return 0.8 + Math.random() * 0.2;
            }
            const consonants = ['b', 'p', 'm', 'f', 'd', 't', 'n', 'l', 'g', 'k', 'h'];
            if (consonants.some(c => lowerChar.includes(c))) {
                return 0.3 + Math.random() * 0.3;
            }
            return 0.1 + Math.random() * 0.2;
        },

        /**
         * =============================================================
         *  以下为旧版方法, 保留备用
         * =============================================================
         */

        startLipAnimation: function() {
            if (window.Live2DManager && typeof window.Live2DManager.setMouthOpen === 'function') {
                window.Live2DManager.setMouthOpen(true);
            }
        },

        stopLipAnimation: function() {
            if (window.Live2DManager && typeof window.Live2DManager.setMouthOpen === 'function') {
                window.Live2DManager.setMouthOpen(false);
            }
        },

        updateLipSync: function(charIndex, text) {
            const char = text[charIndex] || '';
            const intensity = this.calculateMouthIntensity(char);
            if (window.Live2DManager && typeof window.Live2DManager.updateMouthWithChar === 'function') {
                window.Live2DManager.updateMouthWithChar(char, intensity);
            } else if (window.Live2DManager && typeof window.Live2DManager.updateMouthShape === 'function') {
                window.Live2DManager.updateMouthShape(intensity);
            }
        },

        calculateMouthIntensity: function(char) {
            const vowels = ['a', 'e', 'i', 'o', 'u', 'ü', '啊', '哦', '呃', '咦', '呜'];
            const lowerChar = char.toLowerCase();

            if (vowels.some(v => lowerChar.includes(v))) {
                return 0.8 + Math.random() * 0.2;
            }

            const consonants = ['b', 'p', 'm', 'f'];
            if (consonants.some(c => lowerChar.includes(c))) {
                return 0.3 + Math.random() * 0.3;
            }

            return 0.1 + Math.random() * 0.2;
        },

        onListeningChange: function(isListening) {
            const indicator = document.getElementById('listening-indicator');
            if (indicator) {
                indicator.style.display = isListening ? 'block' : 'none';
            }
        }
    };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => window.VoiceInteraction.init());
    } else {
        window.VoiceInteraction.init();
    }
})();
