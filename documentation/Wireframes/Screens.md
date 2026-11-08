# NVP LEDGER — UI Wireframes & Screen Layouts

**Project:** NVP LEDGER  
**Document:** UI Wireframes and Screen Layouts  
**Status:** Proposed Design  

---

## 1. Document Purpose

This document outlines the proposed user interface structure and screen layouts for NVP LEDGER, a personal budget tracking application.

It serves as a design reference for the development of the application's landing page, authentication screens, financial dashboard and supporting features.

The objective is to establish a consistent, intuitive and visually appealing user experience before implementation begins.

## 2. Overall Design Direction

NVP LEDGER follows a soft, airy and sophisticated visual direction.

The interface combines a clean financial dashboard with a distinctive visual identity built around translucent glass effects, subtle gradients and carefully placed three-dimensional elements.

### 2.1 Visual Identity

- **Primary colour:** Muted blue.
- **Accent colour:** Cobalt blue.
- **Supporting colours:** Pearl white, soft lavender and cool grey.
- **Typography:** Manrope for headings and Inter for body text and financial figures.
- **Visual style:** Light glassmorphism and sculptural 3D minimalism.
- **Brand symbol:** Three floating, layered geometric forms representing balance.

### 2.2 Design Principles

1. **Clarity:** Financial information must be easy to understand.
2. **Simplicity:** Common actions should require as few steps as possible.
3. **Consistency:** Screens should follow a unified visual language.
4. **Accessibility:** Text, figures and controls must remain readable.
5. **Responsiveness:** The interface must adapt to desktop, tablet and mobile screens.

Decorative elements must support the experience without distracting users from their financial information.
---

## 3. Public Landing Page

### 3.1 Purpose

The landing page introduces NVP LEDGER to visitors, communicates its value and encourages users to register or log in.

It establishes the application's visual identity before introducing its financial management features.

### 3.2 Desktop Layout

The landing page will follow a spacious, continuous layout.

#### A. Navigation Bar

The navigation bar appears at the top of the page.

Elements:
- NVP LEDGER logo and wordmark.
- Home.
- Features.
- How It Works.
- About.
- Log In button.
- Get Started button.

#### B. Hero Section

The hero section introduces the product and its main purpose.

Left side:
- Short introductory label: Personal Finance.
- Main heading: Find Your Financial Balance.
- Supporting description.
- Get Started button.
- See How It Works button.

Right side:
- Large three-dimensional representation of the NVP LEDGER layered glass symbol.
- Soft pearlescent lighting.
- Subtle blue and lavender reflections.

The hero must communicate the product's identity without overwhelming the introductory text.

#### C. Product Preview

Introduces the NVP LEDGER financial dashboard.

The preview highlights:
- Financial overview.
- Income and expenses.
- Monthly budget progress.
- Spending charts.
- Financial insights.

#### D. Features Section

Highlights the main application capabilities:

1. Transaction Tracking
2. Monthly Budget Management
3. Custom Categories
4. Spending Insights and Reports
5. Budget Notifications

#### E. How It Works

Provides a simple explanation of the user journey:

1. Create an account.
2. Record income and expenses.
3. Set monthly budgets.
4. Monitor spending and financial progress.

#### F. Final Call to Action

A closing section encourages visitors to get started with NVP LEDGER.

### 3.3 Visual Layout Reference

Desktop screen structure:

    ------------------------------------------------
    LOGO        HOME  FEATURES  HOW IT WORKS  ABOUT
                                        LOG IN  START
    ------------------------------------------------

    PERSONAL FINANCE

    Find Your                     Three-Layer
    Financial Balance.            Glass Sculpture

    Supporting description       3D Hero Visual

    [Get Started] [See How It Works]

    ------------------------------------------------
    PRODUCT PREVIEW

    Your Money, At a Glance.

    Financial Dashboard Preview
    ------------------------------------------------
    FEATURES
    ------------------------------------------------
    HOW IT WORKS
    ------------------------------------------------
    FINAL CALL TO ACTION
    ------------------------------------------------

### 3.4 Responsive Behaviour

On smaller screens:

- Navigation links collapse into a mobile menu.
- The hero content and 3D visual stack vertically.
- Buttons remain easy to access.
- Feature sections adapt to a single-column layout.
- Text and visuals resize to prevent horizontal scrolling.
---

## 4. Authentication Screens

### 4.1 Purpose

The authentication screens allow users to securely access NVP LEDGER or create a new account.

The interface will maintain the application's light, minimal and pearlescent visual identity.

### 4.2 Login Screen

The login screen allows registered users to access their accounts.

#### Layout Elements

- NVP LEDGER logo and wordmark.
- Welcome heading.
- Short introductory message.
- Email address field.
- Password field.
- Password visibility control.
- Log In button.
- Link to the registration screen.

#### Layout Reference

    -----------------------------------------
              NVP LEDGER LOGO

              Welcome Back

        Sign in to access your finances.

              Email Address
        [________________________]

              Password
        [________________________]

                 [Log In]

          Don't have an account?
                 Register
    -----------------------------------------

### 4.3 Registration Screen

The registration screen allows new users to create an account.

#### Layout Elements

- NVP LEDGER logo and wordmark.
- Create Account heading.
- Full Name field.
- Email Address field.
- Password field.
- Confirm Password field.
- Create Account button.
- Link to the login screen.

#### Layout Reference

    -----------------------------------------
              NVP LEDGER LOGO

              Create Account

        Start managing your money with NVP.

              Full Name
        [________________________]

              Email Address
        [________________________]

              Password
        [________________________]

              Confirm Password
        [________________________]

              [Create Account]

          Already registered?
                 Log In
    -----------------------------------------

### 4.4 Validation and User Feedback

The authentication screens must provide clear feedback when:

- A required field is empty.
- An email address is invalid.
- An email address is already registered.
- Passwords do not meet the required rules.
- The password and confirmation do not match.
- Login credentials are incorrect.

Validation messages should be displayed clearly without disrupting the layout.

### 4.5 Security Considerations

- Passwords must be securely hashed before storage.
- Authentication must be handled by the backend.
- User access must respect the application's assigned roles.
- Administrative access must not be available through ordinary user registration.

### 4.6 Responsive Behaviour

- Authentication forms should remain centred and readable.
- Form fields and buttons must adapt to smaller screens.
- The layout must support desktop, tablet and mobile devices.

---

## 5. Main Financial Dashboard

### 5.1 Purpose

The financial dashboard provides users with a central overview of their financial activity.

It allows users to monitor income, expenses, remaining money, available-to-spend estimates, monthly budgets and spending patterns.

The dashboard follows a personalised, clean and data-focused layout.

### 5.2 Welcome Area

The dashboard begins with a personalised greeting.

Example:

"Good evening, [First Name]."

"Here's where your money stands today."

The selected reporting period is displayed near the top of the dashboard.

Available reporting periods:
- Weekly
- Monthly
- Yearly

Monthly is selected by default.

The reporting period updates relevant charts and spending insights. Monthly budget allocations remain tied to their selected budget month.

### 5.3 Financial Overview

The financial overview displays four important figures:

1. Total Income
2. Total Expenses
3. Remaining Money
4. Available to Spend

#### Financial Calculations

Remaining Money:
Total recorded income minus total recorded expenses.

Available to Spend:
Remaining money minus unspent amounts allocated to budgets.

Available-to-spend figures must be presented as estimates based on recorded financial activity and budget allocations, not as verified bank balances.

### 5.4 Monthly Budget Progress

The dashboard displays an overview of the user's monthly budget allocations.

Each budget category includes:
- Category name.
- Amount spent.
- Monthly budget limit.
- Remaining budget amount.
- Visual progress indicator.

Budget progress indicators use subtle colours.

### 5.5 Budget Notifications

The dashboard displays notifications when users approach or exceed their monthly budget limits.

Notification thresholds:
- 80% budget usage: Warning notification.
- 100% budget usage: Budget limit reached or exceeded.

When multiple budgets require attention, notifications should be grouped into one compact dashboard notification.

Selecting the notification takes the user to the relevant budget details.

### 5.6 Your Money Insights

Your Money Insights provides users with meaningful observations based on their recorded financial activity.

Each insight should communicate:
- The financial observation.
- The figures supporting the observation.
- Why the observation matters.
- A relevant action the user can take.

Example:

"Your transport budget is nearing its limit."

The system should display one prominent insight on the dashboard, with an option to explore additional insights.

Insights must be based on available financial data and should provide guidance without judging or discouraging users.

Comparisons with previous periods should only appear when sufficient historical data is available.

### 5.7 Financial Charts

The dashboard includes at least two financial charts.

#### A. Income vs Expenses

A chart comparing recorded income and expenses across reporting periods.

#### B. Spending by Category

A horizontal bar chart showing the amount spent in each category.

Categories are arranged from highest to lowest spending.

Each category displays its actual spending amount.

Selecting a category bar opens the Transactions screen with the selected category and reporting period applied as filters.

### 5.8 Recent Activity

The dashboard displays the three most recent recorded transactions.

Each transaction includes:
- Category icon.
- Category or transaction name.
- Transaction date.
- Transaction amount.
- Income or expense indicator.

A "View All" option takes users to the full Transactions screen.

Recent activity always displays the latest three transactions, regardless of the selected reporting period.

### 5.9 Add Transaction Action

An Add Transaction action remains easily accessible throughout the application.

Selecting it opens a side panel from the right.

The panel contains:
- Income or Expense selection.
- Amount.
- Category.
- Date.
- Optional note.
- Save Transaction button.

The date defaults to the current date.

Categories adjust according to whether the user selects Income or Expense.

On mobile devices, the side panel becomes a full-screen form.

### 5.10 Dashboard Navigation

The desktop application uses a left-hand sidebar.

Navigation items:

1. Overview
2. Transactions
3. Budgets
4. Categories
5. Reports
6. Settings

The Add Transaction action remains prominent and accessible throughout the application.

On smaller screens, the sidebar becomes a compact mobile navigation menu.

### 5.11 Visual Design

The dashboard follows the established NVP LEDGER visual identity:

- Light pearl and soft blue backgrounds.
- Muted blue as the primary brand colour.
- Cobalt blue for important actions.
- Subtle glass effects.
- Minimal shadows and clean surfaces.
- Clear typography and readable financial figures.
- Selective three-dimensional visual accents.

Financial information must remain the primary focus.

### 5.12 Responsive Behaviour

The dashboard must adapt to desktop, tablet and mobile screens.

- Financial summary cards rearrange to fit smaller screens.
- Charts resize without losing readability.
- Navigation becomes mobile-friendly.
- The Add Transaction panel becomes full-screen on mobile.
- Transaction information remains easy to scan.

---

## 6. Transactions Screen

### 6.1 Purpose

The Transactions screen allows users to manage all their recorded income and expenses.

Users can view, search, filter, add, edit and delete transactions.

### 6.2 Screen Layout

The screen contains:

- Page heading: Transactions.
- Short descriptive subtitle.
- Add Transaction button.
- Search field.
- Transaction type filter.
- Category filter.
- Date range filter.
- Amount filter.
- Transaction list or table.

### 6.3 Transaction Records

Each transaction displays:

- Transaction description or category.
- Transaction type (Income or Expense).
- Category.
- Transaction date.
- Amount.
- Available actions.

Income and expenses must be visually distinguishable.

### 6.4 Search and Filtering

Users must be able to search and filter transactions using:

- Transaction description or note.
- Transaction type.
- Category.
- Date range.
- Minimum and maximum amount.

Users should be able to combine filters to narrow down their results.

A clear filters option should restore the full transaction list.

### 6.5 Add Transaction

The Add Transaction button opens the previously defined right-side transaction panel.

The form includes:

- Income or Expense selection.
- Amount.
- Category.
- Date.
- Optional note.
- Save Transaction button.

The transaction type determines which categories are available.

### 6.6 Edit Transaction

Users can select an existing transaction and update its information.

Editable fields include:

- Transaction type.
- Amount.
- Category.
- Date.
- Note.

Changes must be validated before being saved.

### 6.7 Delete Transaction

Users can delete an existing transaction.

Before deletion, the application displays a confirmation message to prevent accidental removal.

After successful deletion, the transaction list and relevant financial summaries must update.

### 6.8 User Feedback

The screen must provide appropriate feedback when:

- A transaction is successfully added.
- A transaction is successfully updated.
- A transaction is successfully deleted.
- No transactions match the selected filters.
- Required fields are missing or invalid.

### 6.9 Responsive Behaviour

- Desktop displays transactions in a structured table.
- Tablet layouts adapt to available screen space.
- Mobile devices use a compact transaction list.
- Search and filter controls remain accessible.
- Transaction actions must remain easy to use on smaller screens.

---

## 7. Budgets Screen

### 7.1 Purpose

The Budgets screen allows users to create, manage and monitor monthly spending limits for their expense categories.

Users can allocate money to specific categories and track their spending against those allocations.

### 7.2 Screen Layout

The screen contains:

- Page heading: Monthly Budgets.
- Selected budget month and year.
- Total allocated budget.
- Total amount spent.
- Remaining budget amount.
- Add Budget button.
- Budget category cards or list.

### 7.3 Budget Category Display

Each budget displays:

- Category name.
- Monthly spending limit.
- Amount spent.
- Remaining budget.
- Percentage of budget used.
- Visual progress indicator.

Budgets are displayed clearly and ordered to make those requiring attention easy to identify.

### 7.4 Create Budget

Users can create a budget for an existing expense category.

The form includes:

- Expense category.
- Monthly budget limit.
- Budget month.
- Budget year.
- Save Budget button.

Only expense categories can be assigned budgets.

A user cannot create duplicate budgets for the same category and month.

### 7.5 Edit Budget

Users can update an existing budget's monthly limit.

Changes must be validated before being saved.

### 7.6 Delete Budget

Users can delete an existing budget.

A confirmation message must appear before deletion.

Deleting a budget must not delete its associated transactions.

### 7.7 Budget Monitoring and Alerts

The application monitors spending against each category's monthly allocation.

Alert thresholds:

- Below 80%: Normal budget progress.
- At 80%: Warning notification.
- At 100%: Budget limit reached or exceeded.

The interface uses subtle visual indicators:

- Muted blue for normal progress.
- Amber for approaching the budget limit.
- Red for reaching or exceeding the budget limit.

The remaining budget amount must be visible.

### 7.8 Dashboard Integration

Budget information is shared with the main dashboard.

The dashboard displays:
- A summary of monthly budget progress.
- Relevant budget notifications.
- A grouped notification when multiple budgets require attention.

Selecting a notification takes the user to the relevant budget details.

### 7.9 Validation Rules

- Budget limits must be greater than zero.
- Only expense categories can have budgets.
- Budget months must be valid.
- Budget years must be valid.
- Duplicate budgets for the same category and month are not allowed.
- Users can only manage their own budgets.

### 7.10 Responsive Behaviour

- Desktop displays budget cards or structured budget rows.
- Tablet layouts adapt to available screen space.
- Mobile devices display budgets in a vertical layout.
- Progress indicators and remaining amounts must remain readable.

---

## 8. Categories Screen

### 8.1 Purpose

The Categories screen allows users to create and manage custom categories for organising their income and expenses.

Categories help users classify transactions and analyse their spending patterns.

### 8.2 Screen Layout

The screen contains:

- Page heading: Categories.
- Short descriptive subtitle.
- Income and Expense category sections.
- Add Category button.
- Category name.
- Category type.
- Available category actions.

### 8.3 Category Organisation

Categories are separated into two groups:

**Income Categories**
- Salary
- Freelance
- Business Income
- Other Income

**Expense Categories**
- Food
- Transport
- Entertainment
- Rent
- Utilities
- Shopping

These examples illustrate possible categories. Users can create their own.

### 8.4 Create Category

Users can create custom categories.

The form includes:

- Category name.
- Category type (Income or Expense).
- Save Category button.

The selected category type determines which transactions can use that category.

### 8.5 Edit Category

Users can update the name of an existing category.

The category type must remain consistent with its associated transactions.

Changes must be validated before being saved.

### 8.6 Delete Category

Users can delete categories that are no longer required.

A confirmation message must appear before deletion.

Categories associated with existing transactions or budgets must not be deleted in a way that damages existing financial records.

The application must provide appropriate feedback when a category cannot be deleted.

### 8.7 Category Integration

Categories are used throughout NVP LEDGER:

- Transaction recording.
- Transaction searching and filtering.
- Monthly budget allocation.
- Spending breakdown charts.
- Financial reports.
- Your Money Insights.

Category types must remain consistent throughout the application.

### 8.8 Validation Rules

- Category names are required.
- Category type must be Income or Expense.
- Users can only manage their own categories.
- Income categories can only be assigned to income transactions.
- Expense categories can only be assigned to expense transactions.
- Only expense categories can be assigned monthly budgets.

### 8.9 Responsive Behaviour

- Desktop displays categories in clearly separated sections.
- Tablet layouts adapt to available screen space.
- Mobile devices use a compact vertical layout.
- Category actions remain accessible on smaller screens.

---

## 9. Reports and Financial Insights

### 9.1 Purpose

The Reports screen provides users with a detailed view of their financial activity through charts, comparisons and meaningful spending insights.

It helps users identify spending patterns and understand how their financial decisions affect their budgets.

### 9.2 Screen Layout

The screen contains:

- Page heading: Reports and Insights.
- Reporting period selector.
- Income vs Expenses chart.
- Spending by Category chart.
- Financial summary.
- Your Money Insights section.

### 9.3 Reporting Periods

Users can select between:

- Weekly
- Monthly
- Yearly

Monthly is selected by default.

Changing the reporting period updates the relevant charts and financial summaries.

### 9.4 Income vs Expenses

A chart compares the user's recorded income and expenses over the selected reporting period.

The chart helps users understand:
- Total income received.
- Total expenses recorded.
- Differences between income and expenses.
- Changes in financial activity over time.

### 9.5 Spending by Category

A horizontal bar chart displays spending amounts across expense categories.

Features include:

- Actual spending amounts displayed beside each category.
- Categories ordered from highest to lowest spending.
- Clear visual comparisons.
- Ability to select a category for further investigation.

Selecting a category opens the Transactions screen with the relevant category and reporting period filters applied.

### 9.6 Your Money Insights

Your Money Insights provides observations based on the user's recorded financial activity.

Examples include:

- Categories approaching their monthly budget limits.
- Categories exceeding their budget limits.
- Spending changes compared with previous periods.
- Categories with particularly high spending.

Each insight should include:
- The observation.
- Supporting financial figures.
- Why it matters.
- A relevant action.

Insights must be evidence-based and should provide helpful guidance without judging users.

Comparisons require sufficient historical transaction data.

### 9.7 Financial Summary

The Reports screen provides a summary of:

- Total income.
- Total expenses.
- Remaining money.
- Spending by category.

Financial figures must be calculated from the user's recorded transactions.

### 9.8 Data Presentation

Charts and financial summaries must follow the NVP LEDGER visual identity.

The interface uses:
- Muted blue chart elements.
- Subtle supporting colours.
- Clear labels and financial values.
- Clean typography.
- Minimal visual decoration.

### 9.9 Responsive Behaviour

- Charts adapt to different screen sizes.
- Financial values remain readable.
- Category labels must not become truncated unnecessarily.
- Filters remain accessible on smaller screens.
- Charts should remain easy to understand on mobile devices.

---

## 10. Settings and Account Management

### 10.1 Purpose

The Settings screen allows users to manage their account information, security preferences and application settings.

### 10.2 Screen Layout

The screen contains:

- Page heading: Settings.
- Account Information.
- Security.
- Notification Preferences.
- Logout option.

### 10.3 Account Information

Users can view and update their personal information.

Fields include:

- Full Name.
- Email Address.

Changes must be validated before being saved.

### 10.4 Security Settings

Users can manage their account security.

Available actions include:

- Change Password.
- Confirm Password Changes.
- Log Out.

Passwords must never be stored in plain text.

### 10.5 Notification Preferences

Users can manage their budget notification preferences.

Notification types include:

- 80% budget usage warnings.
- 100% budget limit notifications.

### 10.6 Account Access

- Users can only access and update their own account information.
- User roles are managed securely by the application.
- Ordinary users cannot assign themselves administrative privileges.
- Logout must securely end the user's authenticated session.

### 10.7 Responsive Behaviour

The Settings screen must remain easy to navigate across desktop, tablet and mobile devices.

---

## 11. Administrator Dashboard

### 11.1 Purpose

The Administrator Dashboard provides authorised administrators with an overview of the application's general usage and activity.

Administrators can monitor aggregate application statistics without accessing individual users' private financial transactions.

### 11.2 Screen Layout

The screen contains:

- Page heading: Administration.
- Total registered users.
- Total active users.
- Overall transaction count.
- General application usage statistics.

### 11.3 Usage Statistics

The administrator can view aggregated information, including:

- Number of registered users.
- Number of active users.
- Total number of recorded transactions.
- General application activity.

Statistics must be presented using summary cards and appropriate charts where useful.

### 11.4 Access Restrictions

- Only authorised administrators can access the Administrator Dashboard.
- Ordinary users must not have access to administrative functions.
- Administrators must not be able to view individual users' financial transactions.
- Administrative access must be enforced by the backend, not only hidden in the interface.

### 11.5 Visual Design

The Administrator Dashboard follows the established NVP LEDGER visual identity.

It uses the same typography, colour palette, spacing and navigation principles as the main application.

### 11.6 Responsive Behaviour

The Administrator Dashboard must adapt to desktop, tablet and mobile screens.