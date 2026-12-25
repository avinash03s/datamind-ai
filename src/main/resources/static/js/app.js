
// ==========================================
// 1. GET HTML ELEMENTS
// ==========================================

const themeButton = document.getElementById("themeButton");
const messageInput = document.getElementById("messageInput");
const sendButton = document.getElementById("sendButton");
const chatMessages = document.getElementById("chatMessages");
const welcomeSection = document.getElementById("welcomeSection");

const newChatButton = document.getElementById("newChatButton");
const menuButton = document.getElementById("menuButton");
const sidebar = document.getElementById("sidebar");

const databasesButton = document.getElementById("databasesButton");
const settingsButton = document.getElementById("settingsButton");
const settingsSubmenu = document.getElementById("settingsSubmenu");

const databaseListContainer = document.getElementById("databaseListContainer");
const databaseList = document.getElementById("databaseList");

const chatArea = document.getElementById("chatArea");
const databaseBrowser = document.getElementById("databaseBrowser");

const browserTitle = document.getElementById("browserTitle");
const browserSubtitle = document.getElementById("browserSubtitle");
const backToChatButton = document.getElementById("backToChatButton");

const tableList = document.getElementById("tableList");
const selectedTableName = document.getElementById("selectedTableName");
const tableRecordCount = document.getElementById("tableRecordCount");
const dataGrid = document.getElementById("dataGrid");

const refreshTableButton = document.getElementById("refreshTableButton");
const previousPageButton = document.getElementById("previousPageButton");
const nextPageButton = document.getElementById("nextPageButton");
const pageInformation = document.getElementById("pageInformation");

const databaseConnectionDot =
    document.getElementById("databaseConnectionDot");

const databaseConnectionStatus =
    document.getElementById("databaseConnectionStatus");


// ==========================================
// 2. BACKEND CONFIGURATION
// ==========================================

const API_BASE_URL = "";

let currentSessionId = null;
let confirmationPending = false;

let selectedDatabase = null;
let selectedTable = null;

let currentPage = 0;
const pageSize = 50;

let totalRows = 0;
let totalPages = 0;


// ==========================================
// 3. THEME FUNCTIONALITY
// ==========================================

const savedTheme = localStorage.getItem("datamind-theme");

if (savedTheme === "dark") {
    document.body.classList.add("dark-theme");
}

themeButton.addEventListener("click", () => {

    document.body.classList.toggle("dark-theme");

    const theme = document.body.classList.contains("dark-theme")
        ? "dark"
        : "light";

    localStorage.setItem("datamind-theme", theme);
});


// ==========================================
// 4. CHAT MESSAGE UI
// ==========================================

function addMessage(message, sender) {

    const messageElement = document.createElement("div");

    messageElement.classList.add(
        "chat-message",
        sender === "user" ? "user-message" : "ai-message"
    );

    messageElement.textContent = message;

    chatMessages.appendChild(messageElement);

    chatMessages.scrollTop = chatMessages.scrollHeight;

    return messageElement;
}


// ==========================================
// 5. LOADING MESSAGE
// ==========================================

function showLoadingMessage() {

    const loadingElement = document.createElement("div");

    loadingElement.classList.add("chat-message", "ai-message");

    loadingElement.textContent = "DataMind AI is thinking...";

    chatMessages.appendChild(loadingElement);

    chatMessages.scrollTop = chatMessages.scrollHeight;

    return loadingElement;
}


// ==========================================
// 6. SEND MESSAGE TO SPRING BOOT
// ==========================================

async function sendMessage() {

    const message = messageInput.value.trim();

    if (!message) {
        return;
    }

    if (confirmationPending) {

        addMessage(
            "Please confirm or cancel the pending SQL operation first.",
            "ai"
        );

        return;
    }

    showChatView();

    chatArea.classList.add("chat-started");

    welcomeSection.style.display = "none";

    addMessage(message, "user");

    messageInput.value = "";

    sendButton.disabled = true;

    const loadingElement = showLoadingMessage();

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/agent/chat`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    message: message,
                    sessionId: currentSessionId
                })
            }
        );

        if (!response.ok) {
            throw new Error(`Backend error: ${response.status}`);
        }

        const data = await response.json();

        currentSessionId = data.sessionId;

        loadingElement.remove();

        addMessage(
            data.response || "No response received.",
            "ai"
        );

        if (data.confirmationRequired) {

            confirmationPending = true;

            showConfirmationButtons();
        }

    } catch (error) {

        loadingElement.remove();

        console.error("Chat API error:", error);

        addMessage(
            "Unable to connect to the backend. Please check whether Spring Boot is running.",
            "ai"
        );

    } finally {

        sendButton.disabled = false;

        messageInput.focus();
    }
}


// ==========================================
// 7. SQL CONFIRMATION BUTTONS
// ==========================================

function showConfirmationButtons() {

    const actionContainer = document.createElement("div");

    actionContainer.classList.add("chat-message", "ai-message");

    const confirmButton = document.createElement("button");
    confirmButton.textContent = "Confirm SQL";

    const cancelButton = document.createElement("button");
    cancelButton.textContent = "Cancel SQL";

    confirmButton.style.marginRight = "10px";

    confirmButton.addEventListener("click", async () => {

        confirmButton.disabled = true;
        cancelButton.disabled = true;

        await handleSqlAction("/api/sql/confirm", actionContainer);
    });

    cancelButton.addEventListener("click", async () => {

        confirmButton.disabled = true;
        cancelButton.disabled = true;

        await handleSqlAction("/api/sql/cancel", actionContainer);
    });

    actionContainer.appendChild(confirmButton);
    actionContainer.appendChild(cancelButton);

    chatMessages.appendChild(actionContainer);

    chatMessages.scrollTop = chatMessages.scrollHeight;
}


// ==========================================
// 8. CONFIRM OR CANCEL SQL API
// ==========================================

async function handleSqlAction(endpoint, actionContainer) {

    try {

        const response = await fetch(
            `${API_BASE_URL}${endpoint}`,
            {
                method: "POST"
            }
        );

        if (!response.ok) {
            throw new Error(`SQL API error: ${response.status}`);
        }

        const result = await response.text();

        actionContainer.remove();

        addMessage(result, "ai");

    } catch (error) {

        console.error("SQL confirmation error:", error);

        addMessage(
            "Unable to process the SQL operation. Please check the backend.",
            "ai"
        );

    } finally {

        confirmationPending = false;
    }
}


// ==========================================
// 9. SEND BUTTON CLICK
// ==========================================

sendButton.addEventListener("click", sendMessage);


// ==========================================
// 10. ENTER KEY FUNCTIONALITY
// ==========================================

messageInput.addEventListener("keydown", (event) => {

    if (event.key === "Enter" && !event.shiftKey) {

        event.preventDefault();

        sendMessage();
    }
});


// ==========================================
// 11. VIEW SWITCHING
// ==========================================

function showChatView() {

    if (databaseBrowser) {
        databaseBrowser.style.display = "none";
    }

    if (chatArea) {
        chatArea.style.display = "flex";
    }

    selectedTable = null;
}

function showDatabaseBrowser() {

    if (chatArea) {
        chatArea.style.display = "none";
    }

    if (databaseBrowser) {
        databaseBrowser.style.display = "flex";
    }
}


// ==========================================
// 12. NEW CHAT FUNCTIONALITY
// ==========================================

newChatButton.addEventListener("click", () => {

    showChatView();

    chatArea.classList.remove("chat-started");

    chatMessages.innerHTML = "";

    welcomeSection.style.display = "flex";

    messageInput.value = "";

    currentSessionId = null;

    confirmationPending = false;
});


// ==========================================
// 13. SIDEBAR MENU
// ==========================================

menuButton.addEventListener("click", () => {

    sidebar.classList.toggle("sidebar-hidden");
});


// ==========================================
// 14. DATABASE LIST TOGGLE AND LOAD
// ==========================================

databasesButton.addEventListener("click", async () => {

    const isDatabaseListOpen =
        window.getComputedStyle(databaseListContainer).display !== "none";

    if (isDatabaseListOpen) {

        databaseListContainer.style.display = "none";

        databasesButton.classList.remove("active");

        return;
    }

    databaseListContainer.style.display = "block";

    databasesButton.classList.add("active");

    databaseList.innerHTML = `
        <p class="database-placeholder">Loading databases...</p>
    `;

    databasesButton.disabled = true;

    try {

        const response = await fetch(`${API_BASE_URL}/api/databases`);

        if (!response.ok) {
            throw new Error(`API error: ${response.status}`);
        }

        const databases = await response.json();

        console.log("Available databases:", databases);

        databaseList.innerHTML = "";

        if (!Array.isArray(databases) || databases.length === 0) {

            databaseList.innerHTML = `
                <p class="database-placeholder">No databases found.</p>
            `;

            return;
        }

        databases.forEach((database) => {

            const databaseName =
                typeof database === "string"
                    ? database
                    : database.database_name ||
                    database.datname ||
                    database.name ||
                    database.databaseName;

            if (!databaseName) {
                return;
            }

            const databaseItem = document.createElement("button");

            databaseItem.type = "button";
            databaseItem.className = "database-item";

            databaseItem.innerHTML = `
                <span class="database-item-icon">🗄️</span>
                <span class="database-item-name"></span>
            `;

            databaseItem.querySelector(".database-item-name")
                .textContent = databaseName;

            databaseItem.addEventListener("click", async () => {

                document.querySelectorAll(".database-item")
                    .forEach(item => item.classList.remove("active"));

                databaseItem.classList.add("active");

                await openDatabase(databaseName);
            });

            databaseList.appendChild(databaseItem);
        });

        if (databaseList.children.length === 0) {

            databaseList.innerHTML = `
                <p class="database-placeholder">
                    No valid database names received.
                </p>
            `;
        }

    } catch (error) {

        console.error("Database loading error:", error);

        databaseList.innerHTML = `
            <p class="database-placeholder">
                Unable to load databases. Please check backend.
            </p>
        `;

    } finally {

        databasesButton.disabled = false;
    }
});


// ==========================================
// 15. OPEN SELECTED DATABASE
// ==========================================

async function openDatabase(databaseName) {

    selectedDatabase = databaseName;

    selectedTable = null;

    currentPage = 0;

    totalRows = 0;
    totalPages = 0;

    showDatabaseBrowser();

    browserTitle.textContent = databaseName;

    browserSubtitle.textContent = "Database Explorer";

    tableList.innerHTML = "";

    const loadingMessage = document.createElement("p");

    loadingMessage.classList.add("browser-loading");

    loadingMessage.textContent = "Loading tables...";

    tableList.appendChild(loadingMessage);

    selectedTableName.textContent = "No table selected";

    tableRecordCount.textContent = "Select a table to view records.";

    dataGrid.innerHTML = `
        <thead>
            <tr>
                <th>Table Preview</th>
            </tr>
        </thead>
        <tbody>
            <tr>
                <td class="browser-empty-state">
                    Select a table to display its data.
                </td>
            </tr>
        </tbody>
    `;

    updatePagination();

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/database-browser/${encodeURIComponent(databaseName)}/tables`
        );

        if (!response.ok) {
            throw new Error(`Unable to load tables: ${response.status}`);
        }

        const tables = await response.json();

        tableList.innerHTML = "";

        if (!Array.isArray(tables) || tables.length === 0) {

            showTableListMessage("No tables found in this database.");

            return;
        }

        tables.forEach((table) => {

            const tableName =
                typeof table === "string"
                    ? table
                    : table.tableName ||
                    table.table_name ||
                    table.name;

            if (!tableName) {
                return;
            }

            const tableButton = document.createElement("button");

            tableButton.type = "button";
            tableButton.classList.add("table-list-item");

            const icon = document.createElement("span");

            icon.classList.add("table-list-item-icon");
            icon.textContent = "▦";

            const name = document.createElement("span");
            name.textContent = tableName;

            tableButton.appendChild(icon);
            tableButton.appendChild(name);

            tableButton.addEventListener("click", async () => {

                document.querySelectorAll(".table-list-item")
                    .forEach(item => item.classList.remove("active"));

                tableButton.classList.add("active");

                await openTable(tableName, 0);
            });

            tableList.appendChild(tableButton);
        });

        if (tableList.children.length === 0) {

            showTableListMessage("No valid table names received.");
        }

    } catch (error) {

        console.error("Table loading error:", error);

        showTableListMessage(
            "Unable to load tables. Check the backend API."
        );
    }
}


// ==========================================
// 16. SHOW TABLE LIST MESSAGE
// ==========================================

function showTableListMessage(message) {

    tableList.innerHTML = "";

    const messageElement = document.createElement("p");

    messageElement.classList.add("browser-empty-state");

    messageElement.textContent = message;

    tableList.appendChild(messageElement);
}


// ==========================================
// 17. OPEN TABLE AND LOAD RECORDS
// ==========================================

async function openTable(tableName, page = 0) {

    if (!selectedDatabase) {
        return;
    }

    selectedTable = tableName;

    currentPage = page;

    selectedTableName.textContent = tableName;

    tableRecordCount.textContent = "Loading records...";

    dataGrid.innerHTML = `
        <tbody>
            <tr>
                <td class="browser-loading">
                    Loading table records...
                </td>
            </tr>
        </tbody>
    `;

    updatePagination();

    try {

        const url =
            `${API_BASE_URL}/api/database-browser/` +
            `${encodeURIComponent(selectedDatabase)}/tables/` +
            `${encodeURIComponent(tableName)}/data` +
            `?page=${currentPage}&size=${pageSize}`;

        const response = await fetch(url);

        if (!response.ok) {
            throw new Error(`Unable to load table data: ${response.status}`);
        }

        const tableData = await response.json();

        renderTableData(tableData);

    } catch (error) {

        console.error("Table data error:", error);

        tableRecordCount.textContent = "Unable to load records.";

        dataGrid.innerHTML = `
            <tbody>
                <tr>
                    <td class="browser-empty-state">
                        Unable to load table data. Check the backend API.
                    </td>
                </tr>
            </tbody>
        `;
    }
}


// ==========================================
// 18. RENDER TABLE DATA
// ==========================================

function renderTableData(tableData) {

    const columns = tableData.columns || [];

    const rows = tableData.rows || [];

    totalRows = Number(tableData.totalRows || 0);

    totalPages = Math.ceil(totalRows / pageSize);

    currentPage = Number(
        tableData.page !== undefined
            ? tableData.page
            : currentPage
    );

    tableRecordCount.textContent = `${totalRows} records`;

    dataGrid.innerHTML = "";

    const thead = document.createElement("thead");

    const headerRow = document.createElement("tr");

    const numberHeader = document.createElement("th");

    numberHeader.textContent = "#";

    headerRow.appendChild(numberHeader);

    columns.forEach((column) => {

        const th = document.createElement("th");

        const columnName =
            column.name ||
            column.columnName ||
            column.column_name;

        const columnType =
            column.type ||
            column.dataType ||
            column.data_type ||
            "Unknown";

        const isPrimaryKey =
            column.primaryKey === true ||
            column.primary_key === true;

        const nameElement = document.createElement("div");

        nameElement.textContent = columnName || "Column";

        const typeElement = document.createElement("div");

        typeElement.classList.add("column-type");

        typeElement.textContent =
            `${columnType}${isPrimaryKey ? " • PRIMARY KEY" : ""}`;

        th.appendChild(nameElement);
        th.appendChild(typeElement);

        headerRow.appendChild(th);
    });

    thead.appendChild(headerRow);

    dataGrid.appendChild(thead);

    const tbody = document.createElement("tbody");

    if (rows.length === 0) {

        const emptyRow = document.createElement("tr");

        const emptyCell = document.createElement("td");

        emptyCell.colSpan = Math.max(columns.length + 1, 1);

        emptyCell.classList.add("browser-empty-state");

        emptyCell.textContent = "No records found in this table.";

        emptyRow.appendChild(emptyCell);

        tbody.appendChild(emptyRow);

    } else {

        rows.forEach((row, index) => {

            const tr = document.createElement("tr");

            const numberCell = document.createElement("td");

            numberCell.textContent =
                String(currentPage * pageSize + index + 1);

            tr.appendChild(numberCell);

            columns.forEach((column, columnIndex) => {

                const td = document.createElement("td");

                const columnName =
                    column.name ||
                    column.columnName ||
                    column.column_name;

                let value;

                if (Array.isArray(row)) {

                    value = row[columnIndex];

                } else if (row && typeof row === "object") {

                    value = row[columnName];

                } else {

                    value = row;
                }

                if (value === null || value === undefined) {

                    td.textContent = "NULL";

                    td.classList.add("column-type");

                } else if (typeof value === "object") {

                    td.textContent = JSON.stringify(value);

                } else {

                    td.textContent = String(value);
                }

                tr.appendChild(td);
            });

            tbody.appendChild(tr);
        });
    }

    dataGrid.appendChild(tbody);

    updatePagination();
}


// ==========================================
// 19. PAGINATION
// ==========================================

function updatePagination() {

    const pageNumber = currentPage + 1;

    pageInformation.textContent =
        `Page ${pageNumber} of ${Math.max(totalPages, 1)}`;

    previousPageButton.disabled =
        currentPage <= 0 || !selectedTable;

    nextPageButton.disabled =
        currentPage >= totalPages - 1 || !selectedTable;
}

previousPageButton.addEventListener("click", async () => {

    if (currentPage > 0 && selectedTable) {

        await openTable(selectedTable, currentPage - 1);
    }
});

nextPageButton.addEventListener("click", async () => {

    if (currentPage < totalPages - 1 && selectedTable) {

        await openTable(selectedTable, currentPage + 1);
    }
});


// ==========================================
// 20. REFRESH SELECTED TABLE
// ==========================================

refreshTableButton.addEventListener("click", async () => {

    if (selectedTable) {

        await openTable(selectedTable, currentPage);

    } else if (selectedDatabase) {

        await openDatabase(selectedDatabase);
    }
});


// ==========================================
// 21. BACK TO CHAT
// ==========================================

backToChatButton.addEventListener("click", () => {

    showChatView();
});


// ==========================================
// 22. SETTINGS BUTTON
// ==========================================

settingsButton.addEventListener("click", () => {

    if (!settingsSubmenu) {
        return;
    }

    const willOpen = !settingsSubmenu.classList.contains(
        "settings-submenu-open"
    );

    settingsSubmenu.classList.toggle(
        "settings-submenu-open",
        willOpen
    );

    settingsButton.setAttribute(
        "aria-expanded",
        String(willOpen)
    );
});


// ==========================================
// 23. DATABASE CONNECTION STATUS UI
// ==========================================

function updateDatabaseConnectionStatus(connected) {

    if (databaseConnectionDot) {

        databaseConnectionDot.classList.toggle(
            "connected-dot",
            connected
        );

        databaseConnectionDot.classList.toggle(
            "disconnected-dot",
            !connected
        );

        databaseConnectionDot.setAttribute(
            "aria-label",
            connected
                ? "Database connected"
                : "Database disconnected"
        );
    }

    if (databaseConnectionStatus) {

        databaseConnectionStatus.textContent =
            connected ? "● Connected" : "● Disconnected";

        databaseConnectionStatus.classList.toggle(
            "connected-status",
            connected
        );

        databaseConnectionStatus.classList.toggle(
            "disconnected-status",
            !connected
        );
    }
}


// ==========================================
// 24. CHECK DATABASE CONNECTION RESPONSE
// ==========================================

function isDatabaseConnected(info) {

    if (typeof info === "boolean") {
        return info;
    }

    if (typeof info === "string") {

        const value = info.toLowerCase();

        if (
            /disconnected|failed|error|down|offline|inactive/.test(value)
        ) {
            return false;
        }

        if (
            /connected|success|online|active/.test(value)
        ) {
            return true;
        }

        return true;
    }

    if (!info || typeof info !== "object") {
        return false;
    }

    const statusKeys = [
        "connected",
        "isConnected",
        "success",
        "connectionSuccessful"
    ];

    for (const key of statusKeys) {

        if (typeof info[key] === "boolean") {
            return info[key];
        }
    }

    const stateText = [
        info.status,
        info.connectionStatus,
        info.state,
        info.message
    ]
        .filter(value => typeof value === "string")
        .join(" ")
        .toLowerCase();

    if (
        /disconnected|failed|error|down|offline|inactive/.test(stateText)
    ) {
        return false;
    }

    if (
        /connected|success|online|active/.test(stateText)
    ) {
        return true;
    }

    if (/^up$/.test(stateText.trim())) {
        return true;
    }

    return true;
}


// ==========================================
// 25. TEST DATABASE CONNECTION
// ==========================================

async function checkDatabaseConnection() {

    updateDatabaseConnectionStatus(false);

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/database/connection`,
            {
                cache: "no-store"
            }
        );

        if (!response.ok) {
            throw new Error(
                `Database connection failed: ${response.status}`
            );
        }

        const contentType =
            response.headers.get("content-type") || "";

        let databaseInfo;

        if (contentType.includes("application/json")) {

            databaseInfo = await response.json();

        } else {

            databaseInfo = await response.text();
        }

        const connected = isDatabaseConnected(databaseInfo);

        updateDatabaseConnectionStatus(connected);

        console.log("Database connection:", databaseInfo);

        return databaseInfo;

    } catch (error) {

        console.error("Database connection error:", error);

        updateDatabaseConnectionStatus(false);

        return null;
    }
}


// ==========================================
// 26. INITIALIZE APPLICATION
// ==========================================

checkDatabaseConnection();
