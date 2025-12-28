# 💳 Digital Banking Management Application

A **full-stack digital banking management system** built with  
**Angular** (frontend) and **Spring Boot** (backend).

This application allows administrators to manage clients, bank accounts,
and transactions while enforcing real banking business rules with a
modern and professional user interface.

---

## 🚀 Features

### 🔐 Authentication
- Secure login system
- Role-based access (Admin / User)
- Professional login UI

### 👤 Client Management
- Create, view, update, and delete clients
- Client status:
  - `CREATED`
  - `ACTIVATED`
  - `SUSPENDED`
- Client status is automatically updated based on account states

### 🏦 Account Management
- Create and manage bank accounts (Courant / Épargne)
- Account status:
  - `ACTIVE`
  - `SUSPENDED`
- Automatic suspension of all client accounts when a client is suspended

### 💸 Transactions
- Debit and credit operations
- Transfers between accounts
- Business rules enforced:
  - Suspended accounts cannot send or receive money
  - Clear error messages shown to the user when an operation is invalid

### 📊 Dashboard
- Global statistics (clients, accounts, balances)
- Admin dashboard
- Modern sidebar navigation

---

## 🛠️ Technologies Used

### Frontend
- Angular
- TypeScript
- HTML / SCSS
- Bootstrap / Custom UI

### Backend
- Spring Boot
- Spring Data JPA
- Spring Security
- RESTful APIs

### Database
- MySQL (local database)

---
### 🔐 Login Page
Clean and centered login interface with a professional banking look.

<img width="1571" height="764" alt="Screenshot 2025-12-28 204933" src="https://github.com/user-attachments/assets/98af8f83-3809-4197-84a1-bba3ee1bee73" />


---

### 📊 Dashboard – Statistics
Overview of global banking statistics and activity.

<img width="1592" height="2074" alt="screencapture-localhost-4200-dashboard-2025-12-28-20_49_59" src="https://github.com/user-attachments/assets/87e3c984-47c4-4a07-84fb-eda641943b59" />


---

### 👥 Client Management
Client list with status management and quick actions.

<img width="1584" height="764" alt="Screenshot 2025-12-28 205603" src="https://github.com/user-attachments/assets/da07609e-9338-4119-83e9-15474d398ab8" />

---

### 🏦 Client Accounts
Display of client bank accounts with balances and account details.

<img width="1579" height="756" alt="Screenshot 2025-12-28 205108" src="https://github.com/user-attachments/assets/3a7568a4-fc20-4767-8a26-0b8fb9d006e7" />

---

### 💸 Account Operations
Debit, credit, and transfer operations with business rule enforcement.

<img width="1584" height="753" alt="Screenshot 2025-12-28 205143" src="https://github.com/user-attachments/assets/ca161b84-def5-4b99-b862-6d8470694281" />

---

### 🧾 Audit Log
Administrative audit trail for security and traceability.

<img width="1568" height="762" alt="Screenshot 2025-12-28 205202" src="https://github.com/user-attachments/assets/b1aa8d86-aa60-4287-9e4f-0d6704791267" />

