NVP LEDGER: UI Wireframes & Screen Layouts

Project: NVP LEDGER
Document: UI wireframes and screen layouts
Status: Final screen reference, with proposal-only ideas clearly flagged

1. What This Document Is

This is the screen-by-screen reference for the delivered NVP LEDGER app: the public landing page, the login and registration screens, the signed-in financial pages and the admin account directory. It also keeps a few wireframe ideas from the original proposal. Anything that never made it into the build is labelled as proposed, so nothing here reads like a feature you can actually use when you can't.

2. Design Direction

The app runs on the Deep Emerald look: a light grey canvas, white panels, deep emerald accents and muted greens in support. Red only shows up for negative values and warnings.

2.1 Visual Identity
Primary colour: deep emerald
Supporting colours: light neutral grey, white, muted green
Status colour: a restrained red, used for negatives and warnings only
Typography: Manrope for headings, Inter for body text and financial figures
Style: clean surfaces, rounded white panels, subtle shadows
Brand symbol: the NVP geometric mark stays part of the identity
2.2 Design Principles
Clarity: financial info should make sense at a glance
Simplicity: common actions take as few steps as possible
Consistency: every screen speaks the same visual language
Accessibility: text, figures and controls stay readable
Responsiveness: it works on desktop, tablet and mobile

Decoration is there to support the experience, never to pull attention away from the numbers.

3. Public Landing Page
3.1 Purpose

The landing page introduces NVP LEDGER to visitors, explains why it's useful and nudges them to register or log in. It sets the visual tone before anyone sees a single feature.

3.2 Desktop Layout

A spacious, continuous page made up of these sections:

A. Navigation bar

NVP LEDGER logo and wordmark
Home, Features, How It Works, About
Log In and Get Started buttons

B. Hero section
The left side has the eyebrow "Personal finance, made clearer", the heading "Find Your Financial Balance", a short description and links to sign up or jump to How It Works. The geometric sculpture and an illustrative financial snapshot sit on the right, so the message and artwork stay balanced.

C. Product preview
A static preview of the dashboard. It's an illustration, not live data, showing a sample overview, an income and expense chart and monthly budget progress.

D. Features

Transaction tracking
Monthly budget management
Custom categories
An income and expense chart on the dashboard
Budget and transaction notifications

E. How it works

Create an account
Record income and expenses
Set monthly budgets
Keep an eye on spending and progress

F. Final call to action
A closing section that pushes visitors to get started.

3.3 Layout Reference
------------------------------------------------
LOGO        HOME  FEATURES  HOW IT WORKS  ABOUT
                                    LOG IN  START
------------------------------------------------

PERSONAL FINANCE, MADE CLEARER

Find Your                     Geometric
Financial Balance             Hero Sculpture

Supporting description        Illustrative financial snapshot

[Get Started] [Discover how]

------------------------------------------------
PRODUCT PREVIEW

A clearer picture changes everything

Financial Dashboard Preview
------------------------------------------------
FEATURES
------------------------------------------------
HOW IT WORKS
------------------------------------------------
ABOUT
------------------------------------------------
FINAL CALL TO ACTION
FOOTER AND ACCOUNT LINKS
------------------------------------------------
3.4 Responsive Behaviour
Nav links collapse into a mobile menu
Hero text and sculpture stack vertically
Buttons stay easy to tap
Feature sections drop to a single column
Text and visuals resize so nothing scrolls sideways
4. Authentication Screens
4.1 Purpose

These screens let people sign in or create an account. They use the same Deep Emerald colours and typography as the rest of the app.

4.2 Login Screen

Elements

Logo and wordmark
Welcome heading and a short intro
Email and password fields
Log In button
Link to registration

Layout: a split screen, with a brand-story panel (NVP mark and sculpture) next to the sign-in form. On narrow screens the panels adapt to the width available.

BRAND STORY                 SIGN IN
Logo and message            Email address
Geometric artwork           Password
Back to NVP LEDGER          [Log in]
                            Create an account
4.3 Registration Screen

Elements

Logo and wordmark
Create Account heading
Full name, email, password and confirm password fields
Create Account button
Link back to login

Layout: same split design, brand story on one side, the form on the other.

BRAND STORY                 CREATE ACCOUNT
Logo and message            Full name
Geometric artwork           Email address
Back to NVP LEDGER          Password and confirmation
                            [Create account]
                            Log in
4.4 Validation and Feedback

Users get a message when:

a required field is empty
an email address is invalid
an email is already registered
a password doesn't meet the rules
the password and confirmation don't match
login credentials are wrong

Messages appear next to the form without shifting the layout around.

4.5 Security Considerations
Passwords are hashed before they're stored
Authentication is handled by the backend
Access respects assigned roles
Admin access can't be gained through normal registration
4.6 Responsive Behaviour
Forms stay centred and readable
Fields and buttons scale down for smaller screens
Layout supports desktop, tablet and mobile
5. Main Financial Dashboard
5.1 Purpose

The dashboard is the signed-in user's home base. For a selected month it shows income, expenses, net cash flow, budget remaining, budget progress, a time-based income and expense chart and recent transactions. The layout is personal, clean and data-first.

5.2 Welcome Area

The dashboard opens with a welcome heading using the user's name, plus a short supporting line. The selected month and year sit near the top, and the chart has its own separate view controls.

The summary cards and budget overview follow the selected month. The chart can show daily buckets for the month, a Monday-to-Sunday week, or monthly buckets across a chosen year. Changing the chart view doesn't change the month driving the summary.

5.3 Financial Overview

Four figures:

Total income
Total expenses
Net cash flow
Budget remaining

How they're calculated
Net cash flow is monthly income minus monthly expenses. Budget remaining is the total of the monthly budget limits minus spending against those budgets. It is not a bank balance, and it's not an estimate of cash sitting in an account.

5.4 Monthly Budget Progress

An overview of the user's monthly budget allocations. Each budget card shows:

category
amount spent
monthly limit
remaining amount
percentage used
alert status
a visual progress bar

Progress indicators use subtle colours.

5.5 Budget Notifications

The notification bell opens an inbox panel for account activity, including budget alerts when they're switched on.

Thresholds

Below 80%: normal
80% to below 100%: warning
100% or above: exceeded

The panel shows unread status, notification details, loading and error feedback, an empty state, and actions to mark one or all notifications as read. It doesn't group budget alerts into a separate dashboard summary, and there's no dedicated notifications page.

5.6 Insights (original proposal)

The original proposal had a "Your Money Insights" feature. It was not delivered, either as a dashboard section or a standalone screen.

The idea was for each insight to cover:

the observation
the figures behind it
why it matters
an action the user could take

Example: "Your transport budget is nearing its limit"

The layout would have put one prominent insight on the dashboard with an option to explore more. Insights would have drawn on available financial data, offered guidance without judging or discouraging anyone, and only made comparisons when there was enough history. All of this stays a wireframe idea; no insight engine exists.

5.7 Financial Charts

The delivered dashboard has one chart: income vs expenses. A category spending chart was part of the original proposal only.

A. Income vs Expenses
Compares recorded income and expenses across reporting periods.

B. Spending by Category (proposed)
A horizontal bar chart of spending by category was proposed but isn't in the delivered dashboard. The ordering and the link through to filtered transactions were proposal details and aren't implemented.

5.8 Recent Activity

The three most recent transactions, whatever reporting period is selected. Each one shows category, date, type and amount, plus a note when there is one. No category icon is needed.

There's no "View All" action in this section; users open the full list from Transactions in the navigation.

5.9 Add Transaction Action

Add Transaction is available on the dashboard and the Transactions page. On the dashboard it opens a centred modal; on the Transactions page it opens that page's own dialog.

The dialog contains

Income or Expense toggle
Amount
Category
Date (defaults to today)
Optional note
Save Transaction button

Categories change depending on whether Income or Expense is selected. On narrow screens the dialog adapts but keeps its controls and close behaviour.

5.10 Dashboard Navigation

Desktop uses a left sidebar:

Overview
Transactions
Budgets
Categories
Settings
Admin Management (authorised admins only)

Add Transaction lives on the dashboard and Transactions page rather than on every screen. On smaller screens the sidebar becomes a collapsible menu.

5.11 Visual Design
Light grey background, white panels
Deep emerald for primary actions and nav emphasis
Muted greens in support, restrained red for negatives and warnings
Subtle borders and shadows
Clear type and readable figures
NVP geometric mark in the sidebar

The financial info stays the main focus.

5.12 Responsive Behaviour
Summary cards rearrange for smaller screens
Charts resize without losing readability
Navigation turns mobile-friendly
The Add Transaction dialog adapts to mobile widths
Transaction info stays easy to scan
6. Transactions Screen
6.1 Purpose

Where users manage all their recorded income and expenses: view, filter, add, edit and delete.

6.2 Screen Layout
Page heading: Transactions
Short subtitle
Add Transaction button
Date range filters
Category filter
Minimum and maximum amount filters
Sort controls and a paginated table
6.3 Transaction Records

Each row shows:

type (Income or Expense)
category
date
optional note
amount
edit and delete actions

Income and expenses need to look clearly different from each other.

6.4 Filtering and Sorting

Filters for date range, category, minimum amount and maximum amount can be combined. The list sorts by date, amount or category. Text search and a transaction-type filter aren't part of the delivered page. The Clear button resets everything to the unfiltered list.

6.5 Add Transaction

The button opens a modal with:

Income or Expense toggle
Amount
Category
Date
Optional note
Save Transaction button

The type decides which categories are on offer.

6.6 Edit Transaction

Users pick an existing transaction and update its type, amount, category, date or note. Changes are validated before saving.

6.7 Delete Transaction

A confirmation message appears first, to head off accidental deletes. After deletion the transaction list refreshes; dashboard data gets loaded from the dashboard endpoint the next time the dashboard is viewed.

6.8 User Feedback

The screen gives feedback when:

a transaction is added, updated or deleted
no transactions match the filters
required fields are missing or invalid
6.9 Responsive Behaviour
Desktop: structured table
Tablet: adapts to the space available
Mobile: compact transaction list
Filters and actions stay reachable on smaller screens
7. Budgets Screen
7.1 Purpose

Users create, edit, delete and monitor monthly spending limits for expense categories, then track spending against each allocation.

7.2 Screen Layout
Page heading: Budgets
Selected budget month and year, with a month selector
Add Budget button
Budget cards showing limits, spending, remaining amounts, usage percentages and alert statuses
7.3 Budget Category Display

Each budget shows:

category name
monthly limit
amount spent
remaining budget
percentage used
visual progress bar

Cards use progress and status styling to separate normal, warning and exceeded budgets.

7.4 Create Budget

Budgets can be created for an existing expense category. The form has:

expense category
monthly limit
month
year
Save Budget button

Only expense categories can get budgets, and you can't create two budgets for the same category and month.

7.5 Edit Budget

Users can change an existing budget's monthly limit, with validation before saving.

7.6 Delete Budget

A confirmation appears first. Deleting a budget doesn't delete the transactions tied to it.

7.7 Monitoring and Alerts

The app works out spending against each category's allocation and assigns a status.

Thresholds

Below 80%: normal
At 80%: warning notification
At 100% or above: exceeded

Indicators

Muted green for normal progress
Amber when approaching the limit
Red for reaching or exceeding it

The remaining amount always needs to be visible.

7.8 Dashboard Integration

Budget info is shared with the dashboard, which shows the selected month's overview. Budget alerts can also land in the notification inbox when the preference is on. They aren't grouped into a separate dashboard notification, and the notification panel doesn't link straight to budget details.

7.9 Validation Rules
Limits must be greater than zero
Only expense categories can have budgets
Months and years must be valid
No duplicate budgets for the same category and month
Users can only manage their own budgets
7.10 Responsive Behaviour
Desktop: budget cards or structured rows
Tablet: adapts to available space
Mobile: vertical layout
Progress bars and remaining amounts stay readable
8. Categories Screen
8.1 Purpose

Users create, edit and delete their own income and expense categories. Categories are how transactions get classified and spending patterns get analysed.

8.2 Screen Layout
Page heading: Categories
Short subtitle
Separate Income and Expense sections
Add Category button
Category name, type and available actions
8.3 Category Organisation

Categories load for the signed-in account and sit in separate Income and Expense groups. Users make up their own names; the page doesn't depend on a fixed set of sample categories.

8.4 Create Category

The form has:

category name
type (Income or Expense)
Save Category button

The type decides which transactions can use the category.

8.5 Edit Category

Users can rename a category. Its type has to stay consistent with its existing transactions, and changes are validated before saving.

8.6 Delete Category

A confirmation appears first. Categories tied to existing transactions or budgets can't be removed in a way that would damage those records, and the page tells the user when a category can't be deleted because records depend on it.

8.7 Category Integration

Categories feed into:

transaction recording
category selection and filtering on transactions
monthly budget allocation
the dashboard budget overview

Types must stay consistent across the whole app.

8.8 Validation Rules
Names are required
Type must be Income or Expense
Users can only manage their own categories
Income categories only go on income transactions
Expense categories only go on expense transactions
Only expense categories can get monthly budgets
8.9 Responsive Behaviour
Desktop: clearly separated sections
Tablet: adapts to available space
Mobile: compact vertical layout
Actions stay reachable on smaller screens
9. Reports and Financial Insights (original proposal)
9.1 Purpose

The original wireframes proposed a standalone Reports screen with charts and insights. The delivered app has no Reports page and no nav item for one. The dashboard's income and expense chart covers the time-based overview, and everything in this section is proposal material.

9.2 Proposed Layout
Page heading: Reports and Insights
Reporting period selector
Income vs Expenses chart
Spending by Category chart
Financial summary
Your Money Insights section
9.3 Reporting Periods (proposed screen controls)

Weekly, Monthly and Yearly. In the delivered app these controls live on the dashboard chart instead of a separate Reports screen, and switching chart views doesn't change the month used by the summary cards.

9.4 Income vs Expenses

On the dashboard, this chart compares recorded income and expenses over the chosen chart period. It helps users see:

total income received
total expenses recorded
the gap between the two
how activity changes over time
9.5 Spending by Category

A horizontal bar chart by expense category was proposed and not implemented. The idea included:

actual amounts beside each category
categories ordered highest to lowest
clear visual comparisons
the ability to select a category and dig in

Selecting a category to open pre-filtered transactions isn't implemented.

9.6 Your Money Insights

Automated observations were proposed and aren't in the delivered app. Examples:

categories nearing their monthly limits
categories over their limits
spending changes versus earlier periods
categories with unusually high spending

Each insight would have included the observation, supporting figures, why it matters and a relevant action. Guidance was meant to be evidence-based and non-judgmental, and comparisons would only appear with enough historical data.

9.7 Financial Summary

The proposed screen would have summarised:

total income
total expenses
net cash flow and budget remaining
spending by category

All figures would have been calculated from the user's recorded transactions.

9.8 Data Presentation

Proposed charts and summaries were meant to follow the NVP LEDGER identity:

deep emerald and muted green chart elements
restrained supporting colours
clear labels and values
clean typography
minimal decoration
9.9 Proposed Responsive Behaviour
Charts adapt to screen size
Values stay readable
Category labels shouldn't get truncated unnecessarily
Filters stay accessible on smaller screens
Charts stay easy to read on mobile
10. Settings and Account Management
10.1 Purpose

Users update their profile name, change their password, manage notification preferences and pick a date format.

10.2 Screen Layout
Page heading: Settings
Account information
Password and security
Notification preferences
Date format preference
10.3 Account Information

Users can view their account details and edit their full name. The email address is shown read-only and can't be changed here. Changes are validated before saving.

10.4 Security Settings

Users can change their password after confirming the current one. Passwords are never stored in plain text.

10.5 Notification Preferences

Users manage preferences for budget alerts and transaction activity, and choose the date format used when dates are displayed.

10.6 Account Access
Users can only access and update their own account
Roles are managed securely by the app
Ordinary users can't give themselves admin privileges
Logout securely ends the session
10.7 Responsive Behaviour

Settings adapts to desktop, tablet and mobile layouts.

11. Administrator Account Directory
11.1 Purpose

Admin Management is a read-only directory of registered accounts for authorised admins. It gives no aggregate financial data, no general usage stats and no access to anyone's financial records.

11.2 Screen Layout
Page heading: Admin management
Totals for registered accounts, ADMIN accounts and USER accounts
A searchable, role-filterable account directory
Pagination for results
11.3 Account Summary and Directory

Each row shows user ID, full name, email, assigned role and registration date. The summary counts describe accounts only, not how much the app is being used.

11.4 Access Restrictions
Only admins can reach the page and its API
The backend enforces this, so hiding the nav item isn't the only line of defence
The page never exposes users' financial records
11.5 Visual Design

Follows the Deep Emerald identity, with the same typography, colour palette, spacing and navigation principles as the main app.

11.6 Responsive Behaviour

Adapts to desktop, tablet and mobile screens.