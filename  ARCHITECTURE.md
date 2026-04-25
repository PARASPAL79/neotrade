# 🏛️ NeoTrade — System Architecture

> Detailed architecture and design decisions for the NeoTrade paper trading platform.

---

## 📌 Table of Contents
1. [System Overview](#system-overview)
2. [High-Level Architecture](#high-level-architecture)
3. [Data Flow](#data-flow)
4. [Component Deep Dive](#component-deep-dive)
5. [Database Design](#database-design)
6. [Real-time Communication](#real-time-communication)
7. [Security](#security)
8. [Scalability](#scalability)
9. [Failure Handling](#failure-handling)
10. [Future Improvements](#future-improvements)

---

## 🎯 System Overview

NeoTrade is a **3-tier system**:

1. **Client Layer** — Android app (Kotlin + Jetpack Compose)
2. **Application Layer** — Node.js backend on AWS Lightsail
3. **Data Layer** — DynamoDB + Redis + External APIs

### Design Goals
- ⚡ **Low latency** real-time price updates
- 📈 **High throughput** for many concurrent users
- 🔒 **Secure** authentication and data
- 💪 **Resilient** to failures
- 💰 **Cost-effective** (uses AWS free tier)

---

## 🏗️ High-Level Architecture

```
                          ┌──────────────────────┐
                          │   Android Client     │
                          │  (Kotlin + Compose)  │
                          └──────────┬───────────┘
                                     │
                   ┌─────────────────┼─────────────────┐
                   │                 │                 │
              REST API          WebSocket         Local Cache
                   │                 │                 │
                   ▼                 ▼                 ▼
              ┌────────┐        ┌────────┐        ┌────────┐
              │ HTTPS  │        │   WS   │        │  Room  │
              │ Server │        │ Server │        │   DB   │
              └────┬───┘        └────┬───┘        └────────┘
                   │                 │
                   └────────┬────────┘
                            │
                  ┌─────────┴──────────┐
                  │  Application Layer │
                  │  (Express + ws)    │
                  └─────────┬──────────┘
                            │
        ┌───────────────────┼────────────────────┐
        │                   │                    │
        ▼                   ▼                    ▼
   ┌─────────┐         ┌─────────┐          ┌─────────┐
   │ Redis   │         │DynamoDB │          │External │
   │         │         │         │          │  APIs   │
   │ Cache + │         │  • Users│          │         │
   │ Pub/Sub │         │  • Trades│          │ Yahoo  │
   │         │         │  • Wallet│          │  NSE   │
   └─────────┘         └─────────┘          └─────────┘
```

---

## 🔄 Data Flow

### 1. User Authentication Flow

```
┌──────┐     ┌──────────┐     ┌────────────┐     ┌──────────┐
│ App  │────►│ /register│────►│  bcrypt    │────►│DynamoDB  │
│      │     │ /login   │     │  hash      │     │  users   │
│      │◄────│  + token │◄────│            │◄────│  table   │
└──────┘     └──────────┘     └────────────┘     └──────────┘
```

**Steps:**
1. User enters email + password
2. Backend hashes password with bcrypt (10 rounds)
3. Stores in DynamoDB with UUID token
4. Returns token to app
5. App stores token in DataStore (encrypted SharedPreferences)
6. All future requests include `Authorization: <token>` header

### 2. Real-time Price Update Flow

```
Yahoo/NSE API
     │
     │ (every 2-30 sec)
     ▼
┌─────────────┐
│  Backend    │
│   Cache     │ ◄─── In-memory Map<String, Quote>
│   (Map)     │
└──────┬──────┘
       │
       │ publish event
       ▼
┌─────────────┐
│   Redis     │
│  Pub/Sub    │
│             │ ──── Subscribers receive instantly
└──────┬──────┘
       │
       ▼
┌─────────────┐         ┌─────────────┐
│ WebSocket   │ ───────►│   Android   │
│  Broadcast  │         │     App     │
└─────────────┘         └─────────────┘
```

**Why this design?**
- **In-memory Map** — fastest read (microseconds)
- **Redis Pub/Sub** — multi-server sync (when scaled)
- **WebSocket push** — no polling, low bandwidth
- **Minimal payload** — only changed data sent (`{s,p,c,pc,t}`)

### 3. Trade Execution Flow

```
┌────┐  POST /trades   ┌─────────┐                ┌──────────┐
│App │────────────────►│ Backend │ ─── EVENT ────►│ Redis    │
│    │                 │         │  orderPlaced   │ Pub/Sub  │
│    │◄────────────────│  Check  │                └──────────┘
└────┘   Success       │ Wallet  │                     │
                       └────┬────┘                     ▼
                            │                   ┌──────────┐
                            ▼                   │   All    │
                       ┌─────────┐               │ User WS  │
                       │DynamoDB │               │  Sockets │
                       │ Update: │               └──────────┘
                       │ trades  │                     │
                       │ wallet  │                     ▼
                       │portfolio│               ┌──────────┐
                       └─────────┘               │  Notif   │
                                                 │  to App  │
                                                 └──────────┘
```

---

## 🧩 Component Deep Dive

### Android App (Client)

**MVVM Architecture:**
```
View (Compose) → ViewModel → Repository → DataSource
                              │              │
                              │              ├─ Remote (API/WS)
                              │              └─ Local (Room)
                              │
                              └─ Single Source of Truth
```

**Key Modules:**
- `data/api/` — Retrofit + WebSocket
- `data/db/` — Room database
- `data/repository/` — Business logic
- `viewmodel/` — UI state management
- `ui/screens/` — Compose screens
- `di/` — Hilt dependency injection

### Backend (Node.js)

**Layered Architecture:**
```
Routes (Express)
    ↓
Middleware (auth, rate-limit, helmet)
    ↓
Business Logic
    ↓
Data Access (DynamoDB SDK + Redis)
    ↓
External APIs (Yahoo, NSE)
```

**Key Files:**
- `server.js` — Main entry point
- Routes: `/api/auth/*`, `/api/quotes`, `/api/trades`, `/api/wallet`
- WebSocket: `/ws` path
- Health: `/api/health`, `/api/metrics`

---

## 💾 Database Design

### DynamoDB Tables

**1. neotrade-users**
| Attribute | Type | Key |
|-----------|------|-----|
| userId (email) | String | PK |
| name | String | |
| password | String (hashed) | |
| token | String | |
| phone | String | |
| createdAt | String | |

**2. neotrade-wallets**
| Attribute | Type | Key |
|-----------|------|-----|
| userId | String | PK |
| totalBalance | Number | |
| availableBalance | Number | |
| usedMargin | Number | |
| todayPnl | Number | |
| totalPnl | Number | |

**3. neotrade-trades**
| Attribute | Type | Key |
|-----------|------|-----|
| userId | String | PK |
| tradeId | String | SK |
| symbol | String | |
| side | String (BUY/SELL) | |
| quantity | Number | |
| price | Number | |
| pnl | Number | |
| executedAt | String | |

**4. neotrade-portfolios**
| Attribute | Type | Key |
|-----------|------|-----|
| userId | String | PK |
| symbol | String | SK |
| quantity | Number | |
| averagePrice | Number | |

### Why DynamoDB?
- **Serverless** — no server management
- **Auto-scaling** — handles traffic spikes
- **Single-digit ms latency** — perfect for trading
- **Pay-per-request** billing — cost-effective
- **AWS Free Tier** — 25GB free

---

## 📡 Real-time Communication

### WebSocket Protocol

**Client → Server:**
```json
{ "type": "subscribe", "symbols": ["RELIANCE", "TCS"] }
{ "type": "auth", "userId": "user@email.com" }
{ "type": "ping" }
```

**Server → Client (Minimal Payload):**
```json
{
  "type": "prices",
  "data": [
    { "s": "RELIANCE", "p": 1365.0, "c": 5.5, "pc": 0.4, "t": 1729872000000 }
  ]
}
```

**Why minimal payload?**
- Full quote = ~250 bytes
- Minimal = ~60 bytes (75% smaller)
- 1000 users × 30 updates/min = significant bandwidth saved

### Heartbeat & Reconnection

```kotlin
// Android side
client = OkHttpClient.Builder()
    .pingInterval(30, TimeUnit.SECONDS)  // Auto-ping
    .build()

// On disconnect:
delay = min(30_000, 1000 * (1 << reconnectAttempts))  // Exponential backoff
```

**Reconnect schedule:** 1s → 2s → 4s → 8s → 16s → 30s (cap)

---

## 🔒 Security

### Layers of Protection

1. **Helmet** — Security headers (XSS, clickjacking)
2. **CORS** — Cross-origin restrictions
3. **Rate Limiting**:
    - General API: 100 req/min
    - Auth: 5 attempts / 15 min
    - Trades: 30 req/min
4. **bcrypt** password hashing (10 rounds)
5. **UUID tokens** (rotating on each login)
6. **Input validation** — express.json with 10kb limit
7. **DynamoDB IAM** — Role-based access

### Security Best Practices

- ✅ No plain-text passwords
- ✅ HTTPS-ready (TLS termination at LB)
- ✅ SQL injection N/A (NoSQL)
- ✅ Token-based auth (stateless)
- ✅ Rate limiting (DDoS mitigation)
- ❌ Email verification (planned)
- ❌ 2FA (planned with Firebase Phone Auth)

---

## 📈 Scalability

### Current Capacity

| Metric | Limit |
|--------|-------|
| Concurrent users | ~1,000 |
| WebSocket connections | ~5,000 |
| API requests/sec | ~500 |
| Database ops | Auto-scales |

### Scaling Strategy (When Needed)

**Phase 1: Vertical Scaling**
- Upgrade Lightsail instance (2GB → 4GB → 8GB RAM)

**Phase 2: Horizontal Scaling**
```
                ┌─────────────────┐
                │  Load Balancer  │
                │   (AWS ALB)     │
                └────────┬────────┘
                         │
        ┌────────────────┼────────────────┐
        ▼                ▼                ▼
    ┌──────┐         ┌──────┐         ┌──────┐
    │ EC2  │         │ EC2  │         │ EC2  │
    │  #1  │         │  #2  │         │  #3  │
    └──┬───┘         └──┬───┘         └──┬───┘
       │                │                │
       └────────────────┼────────────────┘
                        │
                ┌───────┴────────┐
                │  Redis Cluster │  ◄── Shared state
                │   (Pub/Sub)    │
                └────────────────┘
```

**Phase 3: Microservices**
- **Price Service** — handles market data
- **Order Service** — handles trades
- **User Service** — auth + profile
- **Notification Service** — push + WS

**Phase 4: Multi-region**
- Mumbai (primary) + Singapore (failover)
- Route 53 latency-based routing

---

## 🛡️ Failure Handling

### Client-side Resilience

| Failure | Strategy |
|---------|----------|
| WebSocket disconnect | Exponential backoff reconnect |
| API timeout | 10s timeout + retry |
| No internet | Show offline screen, use Room cache |
| Server error | Display friendly message |
| Stale data | Pull-to-refresh |

### Server-side Resilience

| Failure | Strategy |
|---------|----------|
| Yahoo API down | Fallback to NSE direct |
| NSE blocked | Fallback to Yahoo |
| Redis down | Direct memory cache |
| DynamoDB error | Return cached response |
| OOM | PM2 auto-restart |

### Circuit Breaker Pattern

```javascript
// Pseudo-code
if (yahooFailures > 5) {
    skipYahooFor(60_000);  // 1 min
    useFallbackOnly();
}
```

---

## 🚀 Future Improvements

### Short-term (1-2 weeks)
- [ ] Firebase Phone OTP authentication
- [ ] Push notifications (FCM)
- [ ] HTTPS + custom domain (Route 53 + ACM)
- [ ] Automated CI/CD (GitHub Actions)

### Medium-term (1-2 months)
- [ ] AngelOne SmartAPI for real-time data
- [ ] Microservices split (Price, Order, User)
- [ ] AWS SQS for order queue
- [ ] CloudWatch monitoring + alerts
- [ ] Database read replicas

### Long-term (3-6 months)
- [ ] Multi-region deployment
- [ ] WebSocket cluster with Redis adapter
- [ ] ML-based stock recommendations
- [ ] Social trading features
- [ ] Live tournaments

---

## 📊 Tech Decisions Justification

### Why Kotlin + Compose?
- Modern Android standard
- Less code, more maintainable
- Better state management
- Type-safe UI

### Why Node.js for backend?
- Event-loop perfect for WebSocket
- Same language for full-stack thinking
- Huge npm ecosystem
- Fast iteration

### Why DynamoDB over PostgreSQL?
- Serverless = no DB ops
- Predictable performance
- Auto-scaling
- Free tier generous

### Why Lightsail over EC2?
- Fixed monthly cost (predictable)
- Pre-configured (faster setup)
- Free tier 3 months
- Easy to scale up

### Why WebSocket over Long-polling?
- True real-time (push)
- Lower bandwidth
- Lower server load
- Better UX

---

## 📚 References

- [DynamoDB Best Practices](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/best-practices.html)
- [WebSocket Protocol RFC 6455](https://www.rfc-editor.org/rfc/rfc6455)
- [Redis Pub/Sub](https://redis.io/docs/interact/pubsub/)
- [Jetpack Compose Best Practices](https://developer.android.com/jetpack/compose/performance)

---

**Built with ❤️ as a portfolio project**