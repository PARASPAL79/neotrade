# 📈 NeoTrade — Paper Trading Platform

> **Production-grade paper trading Android app for Indian stock market with real-time data, cloud backend, and Groww-level UI.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-1.7-4285F4?logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![AWS](https://img.shields.io/badge/AWS-Lightsail%20%2B%20DynamoDB-FF9900?logo=amazonaws)](https://aws.amazon.com)
[![Node.js](https://img.shields.io/badge/Node.js-20-339933?logo=nodedotjs)](https://nodejs.org)

---

## 🎯 What is NeoTrade?

NeoTrade is a **fully functional paper trading app** that simulates the Indian stock market experience. Users get **₹10,00,000 virtual money** to practice trading with real-time NSE data — without risking actual money.

Built as a portfolio project demonstrating **production-grade architecture** used by apps like Groww and Zerodha.

---

## ✨ Features

### 📱 User Features
- 🔐 **Email/Password Authentication** (AWS DynamoDB backed)
- 👤 **Biometric Login** (Fingerprint/Face)
- 📊 **Real-time Stock Prices** (NSE — 24 stocks + NIFTY/SENSEX/BANK NIFTY)
- 📈 **Candlestick Charts** (1m, 5m, 15m, 1h, 1d intervals)
- 💰 **Virtual Trading** — Buy/Sell with Market/Limit/SL/SL-M orders
- 🎯 **Stop Loss & Target** auto-execution
- ⏰ **AMO (After Market Orders)** — auto-execute next session
- 📂 **Portfolio Management** with live P&L
- 📜 **Trade History** with detailed order logs
- ⭐ **Watchlist** — track favorite stocks
- 🔍 **Search** with 400ms debounce
- 📊 **F&O Options Chain** (Call/Put with OI, LTP, Volume)
- 📰 **News Feed**
- 🌙 **Dark/Light Mode**
- 📱 **Material You** design system

### 🏗️ Technical Features
- 🔄 **WebSocket Real-time Push** (2-sec updates)
- 🚀 **Auto-reconnect** with exponential backoff
- 💓 **Heartbeat** monitoring
- 🗜️ **GZIP Compression** (70% less data)
- 📦 **Minimal Payload** (only `{s,p,c,pc,t}`)
- 🛡️ **Rate Limiting** (DDoS protection)
- 🔒 **Helmet Security** headers
- 🧊 **Redis Caching** + Pub/Sub
- 📡 **Event-Driven Architecture**
- ☁️ **AWS DynamoDB** for persistent storage

---

## 🏛️ Architecture

```
┌─────────────────────┐         ┌──────────────────────┐
│   Android App       │         │   AWS Lightsail      │
│   (Kotlin+Compose)  │◄───────►│   (Node.js+Express)  │
│                     │  WS+    │                      │
│  • MVVM + Hilt      │  REST   │  • PM2 Process Mgr   │
│  • Room DB (cache)  │         │  • Helmet Security   │
│  • OkHttp WS        │         │  • Rate Limiting     │
│  • DataStore        │         │                      │
└─────────────────────┘         └──────────┬───────────┘
                                            │
                  ┌─────────────────────────┼─────────────────────┐
                  │                         │                     │
                  ▼                         ▼                     ▼
          ┌──────────────┐         ┌──────────────┐      ┌──────────────┐
          │   DynamoDB   │         │    Redis     │      │  Yahoo+NSE   │
          │              │         │              │      │  Market Data │
          │ • Users      │         │ • Cache      │      │              │
          │ • Trades     │         │ • Pub/Sub    │      │ • Real-time  │
          │ • Portfolios │         │ • Real-time  │      │ • Candles    │
          │ • Wallets    │         │   Engine     │      │ • Indices    │
          └──────────────┘         └──────────────┘      └──────────────┘
```

See [ARCHITECTURE.md](./ARCHITECTURE.md) for detailed system design.

---

## 🛠️ Tech Stack

### Frontend (Android)
| Layer | Technology |
|-------|-----------|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Repository Pattern |
| DI | Hilt |
| Networking | Retrofit 2.11 + OkHttp 4.12 |
| WebSocket | OkHttp WebSocket |
| Local DB | Room 2.6.1 |
| Image Loading | Coil 2.7 (with SVG support) |
| Async | Coroutines + Flow |
| Navigation | Navigation Compose 2.8 |
| Auth | Biometric 1.2 + DataStore |

### Backend (AWS)
| Component | Technology |
|-----------|-----------|
| Runtime | Node.js 20 |
| Framework | Express.js |
| Process Manager | PM2 |
| Database | AWS DynamoDB (NoSQL) |
| Cache | Redis (in-memory) |
| Storage | AWS S3 |
| WebSocket | ws library |
| Auth | bcryptjs + UUID tokens |
| Security | Helmet + express-rate-limit |
| Compression | compression (GZIP) |
| Hosting | AWS Lightsail (Mumbai) |

### Data Sources
- **Yahoo Finance API** (free, 15-min delayed)
- **NSE Direct API** (real-time, with cookie auth)

---

## 🚀 Getting Started

### Prerequisites
- Android Studio Hedgehog or later
- JDK 11+
- Android device/emulator (API 26+)

### Clone & Run
```bash
git clone https://github.com/yourusername/neotrade.git
cd neotrade
```

Open in Android Studio → Sync → Run on device/emulator.

### Backend Setup (Optional — already deployed)
Backend is already live at `http://13.127.129.238:3000/`

To run your own backend:
```bash
cd backend
npm install
npm start
```

---

## 📁 Project Structure

```
neotrade/
├── app/
│   └── src/main/java/com/neotrade/app/
│       ├── data/
│       │   ├── api/           # API services, WebSocket, Auth
│       │   ├── db/            # Room database, DAOs
│       │   ├── model/         # Data models
│       │   └── repository/    # Repository pattern
│       ├── di/                # Hilt modules
│       ├── ui/
│       │   ├── components/    # Reusable composables
│       │   ├── navigation/    # Navigation graph
│       │   ├── screens/       # All screens
│       │   └── theme/         # Material theme
│       └── viewmodel/         # ViewModels
├── backend/
│   └── server.js              # Node.js backend
└── docs/
    └── ARCHITECTURE.md        # System design
```

---

## 📊 Performance

| Metric | Value |
|--------|-------|
| Cold Start | < 1.5s |
| Price Update Latency | 2-3 sec |
| API Response (cached) | < 50ms |
| WebSocket Reconnect | < 1s |
| Memory Usage | ~80MB |
| Backend Memory | 18MB |

---

## 🎓 Key Learnings

This project demonstrates:
1. **Real-time architecture** with WebSocket push
2. **Event-driven systems** with Redis Pub/Sub
3. **Cloud database** design (DynamoDB)
4. **Production security** (rate limiting, helmet, bcrypt)
5. **Scalability patterns** (caching, compression, batching)
6. **Modern Android** (Compose, Coroutines, Hilt)
7. **System design** thinking

---

## 🗺️ Roadmap

- [x] Real-time price updates via WebSocket
- [x] AWS cloud backend (Lightsail + DynamoDB)
- [x] User authentication
- [x] Redis caching + Pub/Sub
- [x] Event-driven architecture
- [x] Rate limiting + security
- [ ] Push notifications (FCM)
- [ ] Phone OTP (Firebase Auth)
- [ ] Real-time L2 market depth
- [ ] AngelOne SmartAPI integration (for true real-time)
- [ ] HTTPS + custom domain
- [ ] Multi-region deployment

---

## 📝 License

MIT License — see [LICENSE](./LICENSE) for details.

---

## 👨‍💻 Author

**Paras** — Building production-grade Android apps  
Portfolio project for fintech internship/full-time roles

---

## ⭐ Show Your Support

If you find this project helpful, please give it a star! It helps others discover it.