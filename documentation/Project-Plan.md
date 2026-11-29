NVP LEDGER: Personal Budget and Finance Management System

Project type: Individual software development project
Project number: 1, Personal Budget Tracker
Development period: 4 weeks
Programming language: Java 17
Backend framework: Spring Boot
Frontend: HTML, CSS and vanilla JavaScript
Database: Microsoft SQL Server
Version control: Git and GitHub

Tagline: Know your money. Own your decisions.

1. Project Overview

NVP LEDGER is a web-based personal finance and budget app. It helps signed-in users organise their income and expenses, manage monthly budgets and review their financial activity

What got delivered: transaction and category management, monthly budgets, a dashboard with an income-and-expense chart, persistent notifications and account preferences. The admin side is kept small on purpose, it's a protected account directory and nothing more, with no financial usage stats

2. Problem Statement

A lot of people struggle with money simply because they don't track their income and expenses consistently

Without one central place to do it, it's hard to spot unnecessary spending, keep an eye on monthly costs and stay inside your limits

NVP LEDGER tackles this by giving users one platform to record, organise and monitor their personal finances

3. Project Objectives

These were the original objectives. The Functional Requirements section covers the completed features that answer them

Build a secure personal finance management app
Let users record and manage income and expenses
Provide custom financial categories
Let users set monthly budgets
Show financial info through dashboard totals, budget progress and an income-versus-expense chart
Notify users when spending hits 80% and 100% of a budget
Implement authentication and role-based access control
Provide a responsive, user-friendly interface
4. User Roles
4.1 Standard User

A signed-in user can:

Register, log in and log out
View a dashboard with monthly totals, chart views, budget progress and recent transactions
Add, edit and delete transactions
Create and manage categories
Set monthly category budgets
Review income and expense activity in the dashboard chart
Search and filter transactions
Receive budget and transaction notifications and manage notification preferences
Update account details, change their password and choose display preferences
4.2 Administrator

An administrator can open a role-protected, read-only directory of registered accounts. It supports search, role filtering and pagination, and shows account totals by role

The directory doesn't give general system-usage stats or access to anyone's financial records. Admins can't edit roles or delete accounts through it

5. Functional Requirements

The delivered system supports:

User registration and session-based authentication, with BCrypt-hashed passwords and CSRF protection on state-changing requests
Role-based authorisation for USER and ADMIN accounts, with registration always assigning USER
Create, view, edit, filter and delete income and expense transactions
Create, view, edit and delete user-owned income and expense categories
Monthly budgets for expense categories, with a warning at 80% of the limit and an exceeded state at 100% or more
A dashboard showing selected-month income, expenses, net cash flow and budget remaining, plus a chart with monthly, weekly and yearly views, a budget overview and up to three recent transactions
Persistent notifications for supported budget and transaction events, including read-state management
Management of account profile, password, alert and date-format preferences
A responsive public landing page, authentication pages and authenticated app pages
An ADMIN-only, read-only directory of registered account summaries with totals, search, role filtering and pagination, and no access to financial records
6. Technology Stack
Component	Technology
Programming language	Java 17
Backend	Spring Boot 4.1.2 and Spring MVC
Frontend	HTML5, CSS3 and vanilla JavaScript
UI styling	Project CSS (Bootstrap was in the original proposal but isn't used in the delivered pages)
Database	Microsoft SQL Server
ORM	Spring Data JPA / Hibernate
Security	Spring Security
Testing	JUnit 5 and Mockito
Build	Maven Wrapper
Version control	Git and GitHub

Postman showed up in the original plan as an API testing tool, but the repository has no Postman collection, so its use couldn't be confirmed

7. Implemented Database Design

The app uses the relational SQL Server database NVPLedgerDB, which has five tables:

Users holds account identity, password hash, role, creation date and alert/date-format preferences

Categories holds each user's income and expense categories, with names unique per user

Transactions holds income and expense entries, including amount, date, type and an optional note

Budgets holds monthly limits for user-owned categories and the current alert status

Notifications holds user-owned notification messages, their creation and read times and optional related-entity identifiers

Every table has a primary key, and the schema defines the matching user relationships. Transactions and budgets also use composite foreign keys on (CategoryID, UserID), so they can't reference a category owned by another user. A unique constraint blocks duplicate budgets for the same user, category and month, and the category-uniqueness script blocks duplicate names for a user

Check constraints enforce allowed roles and types, positive financial amounts, valid budget months, notification types and budget alert states. Two rules are validated by the application instead: transaction types matching category types, and budgets being expense-only. More schema detail lives in documentation/Database-ERD.md

8. Four-Week Development Schedule

This is the original four-week plan. It records the intended phases, not a claim that every task happened in exactly this order, since work overlapped as implementation and testing went on

Week 1: Planning and Setup
Finalise project selection
Create the GitHub repository
Prepare project documentation
Design the database ERD
Create application wireframes
Configure the development environment
Week 2: Core Development
Configure Spring Boot
Connect Microsoft SQL Server
Implement user registration and authentication
Implement role-based access control
Develop transaction management
Develop category management
Week 3: Feature Completion
Implement monthly budget management
Develop the financial dashboard
Integrate financial charts
Implement transaction filtering and searching
Implement budget warning notifications
Week 4: Testing and Presentation
Run automated testing
Validate application security
Fix identified bugs
Complete technical documentation
Prepare the demonstration video
Prepare the final presentation
9. Proposed Stretch Goals

Extras that were proposed beyond the delivered scope and are not implemented in the current app:

Savings goals with progress indicators
Recurring financial transactions
CSV bank statement imports
Monthly financial report exports in PDF format
10. Expected Outcome

The project delivers a responsive personal finance app with session-based authentication, account-scoped transaction, category and budget management, dashboard summaries and chart views, persistent notifications and account preferences

Users can review their financial activity and monthly budget progress in one place. Admins can review registered account summaries through a separate protected directory, but they can't reach any individual user's financial data through it