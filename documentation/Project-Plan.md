# NVP LEDGER
## Personal Budget and Finance Management System

**Project Type:** Individual Software Development Project  
**Project Number:** 1 – Personal Budget Tracker  
**Development Period:** 4 Weeks  
**Programming Language:** Java 17  
**Backend Framework:** Spring Boot  
**Frontend:** HTML, CSS, JavaScript and Bootstrap  
**Database:** Microsoft SQL Server  
**Version Control:** Git and GitHub  

**Tagline:** Know your money. Own your decisions.

---

## 1. Project Overview

NVP LEDGER is a web-based Personal Budget and Finance Management System designed to help individuals manage their finances more effectively.

The application will allow users to record income and expenses, create custom financial categories, establish monthly spending budgets and monitor their financial activities through an interactive dashboard.

The system will also provide visual reports and budget notifications to help users understand their spending habits and make informed financial decisions.

## 2. Problem Statement

Many individuals struggle to manage their finances because they do not consistently track their income and expenses.

Without a centralised financial management system, users may find it difficult to identify unnecessary spending, monitor monthly expenses and stay within their financial limits.

NVP LEDGER aims to address this problem by providing a centralised platform for recording, organising and monitoring personal finances.

## 3. Project Objectives

The main objectives are to:

- Develop a secure personal finance management application.
- Allow users to record and manage income and expenses.
- Provide custom financial categories.
- Allow users to establish monthly budgets.
- Display financial information through charts and reports.
- Notify users when spending reaches 80% and 100% of allocated budgets.
- Implement authentication and role-based access control.
- Provide a responsive and user-friendly interface.

## 4. User Roles

### 4.1 Standard User

The standard user will be able to:

- Register, log in and log out.
- View their financial dashboard.
- Add, edit and delete transactions.
- Create and manage categories.
- Set monthly category budgets.
- View spending reports.
- Search and filter transactions.
- Monitor budget warnings.

### 4.2 Administrator

The administrator will be able to:

- Access the administrative dashboard.
- View application usage statistics.
- Monitor general system activity.

Administrators must not have access to individual users' financial transactions.

## 5. Functional Requirements

The system must support the following features:

1. User registration and authentication.
2. Secure password storage using hashing.
3. Role-based access control.
4. Income and expense management.
5. Custom category management.
6. Monthly budget creation and management.
7. Dashboard displaying current-month financial totals.
8. At least two financial charts.
9. Transaction searching and filtering.
10. Budget warnings at 80% and 100%.
11. Administrative usage statistics.

## 6. Proposed Technology Stack

| Component | Technology |
|---|---|
| Programming language | Java 17 |
| Backend | Spring Boot |
| Frontend | HTML, CSS, JavaScript |
| UI framework | Bootstrap |
| Database | Microsoft SQL Server |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security |
| Testing | JUnit 5 and Mockito |
| API testing | Postman |
| Version control | Git and GitHub |

## 7. Proposed Database Design

The application will use a relational database named `BudgetWiseDB`.

The initial database design will contain four core tables:

**Users**
- UserID (Primary Key)
- FullName
- Email
- PasswordHash
- Role
- CreatedAt

**Categories**
- CategoryID (Primary Key)
- UserID (Foreign Key)
- CategoryName
- CategoryType

**Transactions**
- TransactionID (Primary Key)
- UserID (Foreign Key)
- CategoryID (Foreign Key)
- Amount
- Date
- Type
- Note

**Budgets**
- BudgetID (Primary Key)
- UserID (Foreign Key)
- CategoryID (Foreign Key)
- MonthlyLimit
- BudgetMonth
- BudgetYear

The database will use primary and foreign keys to establish relationships and maintain data integrity.

## 8. Four-Week Development Schedule

### Week 1 – Planning and Setup
- Finalise project selection.
- Create GitHub repository.
- Prepare project documentation.
- Design database ERD.
- Create application wireframes.
- Configure the development environment.

### Week 2 – Core Development
- Configure Spring Boot.
- Connect Microsoft SQL Server.
- Implement user registration and authentication.
- Implement role-based access control.
- Develop transaction management.
- Develop category management.

### Week 3 – Feature Completion
- Implement monthly budget management.
- Develop the financial dashboard.
- Integrate financial charts.
- Implement transaction filtering and searching.
- Implement budget warning notifications.

### Week 4 – Testing and Presentation
- Perform automated testing.
- Validate application security.
- Fix identified bugs.
- Complete technical documentation.
- Prepare demonstration video.
- Prepare final presentation.

## 9. Proposed Stretch Goals

After completing all core requirements, the following additional features may be implemented:

- Savings goals with progress indicators.
- Recurring financial transactions.
- CSV bank statement imports.
- Monthly financial report exports in PDF format.

## 10. Expected Outcome

The expected outcome is a fully functional, secure and responsive personal finance management web application.

The completed application should allow users to manage their financial activities efficiently while providing meaningful insights into their spending habits and monthly budgets.
