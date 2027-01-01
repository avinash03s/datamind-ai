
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
const chatHistoryButton = document.getElementById("chatHistoryButton");
const chatHistoryContainer = document.getElementById("chatHistoryContainer");
const chatHistoryList = document.getElementById("chatHistoryList");

const databaseListContainer =
    document.getElementById("databaseListContainer");

const databaseList =
    document.getElementById("databaseList");

// Database browser elements
const chatArea = document.getElementById("chatArea");
const databaseBrowser = document.getElementById("databaseBrowser");

const browserTitle = document.getElementById("browserTitle");
const browserSubtitle = document.getElementById("browserSubtitle");

const backToChatButton =
    document.getElementById("backToChatButton");

const tableList = document.getElementById("tableList");

const selectedTableName =
    document.getElementById("selectedTableName");

const tableRecordCount =
    document.getElementById("tableRecordCount");

const dataGrid = document.getElementById("dataGrid");

const refreshTableButton =
    document.getElementById("refreshTableButton");

const previousPageButton =
    document.getElementById("previousPageButton");

const nextPageButton =
    document.getElementById("nextPageButton");

const pageInformation =
    document.getElementById("pageInformation");

const settingsSubmenu =
    document.getElementById("settingsSubmenu");

// ==========================================
// 2. BACKEND CONFIGURATION
// ==========================================

const API_BASE_URL = "";

let currentSessionId = null;
let currentConversationId = null;
let currentConversation = [];
let conversationStartedAt = null;
let currentHistoryId = null;

let confirmationPending = false;

let chatRequestInProgress = false;
let sqlActionInProgress = false;

// Database browser state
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

if (themeButton) {

    themeButton.addEventListener("click", () => {

        document.body.classList.toggle("dark-theme");

        const theme = document.body.classList.contains("dark-theme")
            ? "dark"
            : "light";

        localStorage.setItem("datamind-theme", theme);
    });
}

// ==========================================
// 4. CHAT MESSAGE UI
// ==========================================

function addMessage(message, sender, options = {}) {

    const messageElement = document.createElement("div");

    messageElement.classList.add(
        "chat-message",
        sender === "user" ? "user-message" : "ai-message"
    );

    messageElement.textContent = String(message);

    chatMessages.appendChild(messageElement);

    if (
        !options.skipHistory &&
        (sender === "user" || sender === "ai")
    ) {

        if (!conversationStartedAt) {
            conversationStartedAt = new Date().toISOString();
        }

        if (!currentHistoryId) {
            currentHistoryId =
                currentSessionId || conversationStartedAt;
        }

        currentConversation.push({
            sender: sender,
            message: String(message),
            time: new Date().toISOString()
        });
    }

    requestAnimationFrame(() => {

        chatMessages.scrollTo({
            top: chatMessages.scrollHeight,
            behavior: "smooth"
        });

    });

    return messageElement;
}

// ==========================================
// 5. LOADING MESSAGE
// ==========================================

function showLoadingMessage() {

    const indicator =
        document.getElementById("aiTypingIndicator");

    if (indicator) {
        indicator.classList.add(
            "is-visible",
            "is-processing"
        );
    }

    return indicator;
}

function hideLoadingMessage() {

    const indicator =
        document.getElementById("aiTypingIndicator");

    if (indicator) {
        indicator.classList.remove(
            "is-visible",
            "is-processing"
        );
    }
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

    if (chatRequestInProgress || sqlActionInProgress) {
        return;
    }

    chatRequestInProgress = true;

    showChatView();

    chatArea.classList.add("chat-started");
    welcomeSection.style.display = "none";

    addMessage(message, "user");

    messageInput.value = "";
    sendButton.disabled = true;

    showLoadingMessage();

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
                    sessionId: currentSessionId,
                    conversationId: currentConversationId
                })
            }
        );

        if (!response.ok) {
            throw new Error(
                `Backend error: ${response.status}`
            );
        }

        const data = await response.json();

        // Preserve current ADK session and conversation.
        currentSessionId =
            data.sessionId || currentSessionId;

        currentConversationId =
            data.conversationId || currentConversationId;

        hideLoadingMessage();

        const aiResponse =
            data.response || "No response received.";

        let downloadUrl = data.downloadUrl || null;
        let exportFileName = data.fileName || null;
        let exportFormat = data.fileFormat || null;

        // Detect Markdown download link if backend fields are missing.
        const markdownMatch = aiResponse.match(
            /\[Download(?:\s+([^\]]+))?\]\(([^)]+)\)/i
        );

        if (markdownMatch) {

            exportFileName =
                exportFileName ||
                markdownMatch[1] ||
                "Database Export";

            if (!downloadUrl) {
                downloadUrl = markdownMatch[2].trim();
            }
        }

        // Convert export:UUID into the actual Spring Boot endpoint.
        if (
            downloadUrl &&
            downloadUrl.startsWith("export:")
        ) {

            const exportId =
                downloadUrl.substring("export:".length).trim();

            downloadUrl =
                `/api/export/download/${encodeURIComponent(exportId)}`;
        }

        // Remove raw Markdown link from the displayed response.
        const cleanResponse = markdownMatch
            ? aiResponse.replace(markdownMatch[0], "").trim()
            : aiResponse;

        // Add the AI response only once.
        const aiMessage = addMessage(
            cleanResponse ||
            (downloadUrl
                ? "Export generated successfully."
                : "No response received."),
            "ai"
        );

        // Render download button when export metadata exists.
        if (downloadUrl) {

            const format =
                (exportFormat || "PDF").toUpperCase();

            const downloadContainer =
                document.createElement("div");

            downloadContainer.className =
                "export-download-container";

            const fileInfo =
                document.createElement("div");

            fileInfo.className = "export-file-info";

            const fileIcon =
                document.createElement("span");

            fileIcon.className = "export-file-icon";

            fileIcon.textContent =
                format === "PDF" ? "📄" :
                    format === "XLSX" ? "📊" :
                        format === "CSV" ? "📑" :
                            format === "SQL" ? "🗄️" : "📝";

            const fileNameElement =
                document.createElement("span");

            fileNameElement.className = "export-file-name";

            fileNameElement.textContent =
                exportFileName || "Database Export";

            const downloadButton =
                document.createElement("a");

            downloadButton.className =
                "export-download-button";

            downloadButton.href =
                /^https?:\/\//i.test(downloadUrl)
                    ? downloadUrl
                    : `${API_BASE_URL}${downloadUrl.startsWith("/")
                        ? ""
                        : "/"}${downloadUrl}`;

            downloadButton.setAttribute("download", "");

            downloadButton.textContent =
                `⬇ Download ${format}`;

            downloadButton.target = "_self";

            fileInfo.appendChild(fileIcon);
            fileInfo.appendChild(fileNameElement);

            downloadContainer.appendChild(fileInfo);
            downloadContainer.appendChild(downloadButton);

            aiMessage.appendChild(downloadContainer);

            chatMessages.scrollTop =
                chatMessages.scrollHeight;
        }

        // ==========================================
        // SQL CONFIRMATION
        // ==========================================

        if (data.confirmationRequired) {

            confirmationPending = true;

            showConfirmationButtons();
        }

        // Refresh PostgreSQL chat history.
        await loadChatHistory();

    } catch (error) {

        console.error("Chat API error:", error);

        addMessage(
            "Unable to process your message. Please check whether Spring Boot is running.",
            "ai"
        );

    } finally {

        chatRequestInProgress = false;

        sendButton.disabled = false;

        hideLoadingMessage();

        messageInput.focus();
    }
}

// ==========================================
// 7. SQL CONFIRMATION BUTTONS
// ==========================================

function showConfirmationButtons() {

    if (
        document.querySelector(".sql-action-container")
    ) {
        return;
    }

    const actionContainer =
        document.createElement("div");

    actionContainer.classList.add(
        "chat-message",
        "ai-message",
        "sql-action-container"
    );

    const confirmButton =
        document.createElement("button");

    confirmButton.type = "button";
    confirmButton.textContent = "Confirm SQL";

    const cancelButton =
        document.createElement("button");

    cancelButton.type = "button";
    cancelButton.textContent = "Cancel SQL";

    confirmButton.style.marginRight = "10px";

    confirmButton.addEventListener("click", async () => {

        if (sqlActionInProgress) {
            return;
        }

        confirmButton.disabled = true;
        cancelButton.disabled = true;

        await handleSqlAction(
            "/api/sql/confirm",
            actionContainer
        );
    });

    cancelButton.addEventListener("click", async () => {

        if (sqlActionInProgress) {
            return;
        }

        confirmButton.disabled = true;
        cancelButton.disabled = true;

        await handleSqlAction(
            "/api/sql/cancel",
            actionContainer
        );
    });

    actionContainer.appendChild(confirmButton);
    actionContainer.appendChild(cancelButton);

    chatMessages.appendChild(actionContainer);

    chatMessages.scrollTop =
        chatMessages.scrollHeight;
}

// ==========================================
// 8. CONFIRM OR CANCEL SQL API
// ==========================================

async function handleSqlAction(endpoint, actionContainer) {

    if (sqlActionInProgress) {
        return;
    }

    sqlActionInProgress = true;

    const isConfirmation =
        endpoint === "/api/sql/confirm";

    const confirmButton =
        actionContainer.querySelector(
            "button:first-child"
        );

    const cancelButton =
        actionContainer.querySelector(
            "button:last-child"
        );

    try {

        const requestOptions = {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            }
        };

        if (isConfirmation) {

            if (!currentSessionId) {

                addMessage(
                    "Current ADK session ID is missing. Start a new conversation.",
                    "ai"
                );

                return;
            }

            requestOptions.body = JSON.stringify({
                sessionId: currentSessionId
            });
        }

        const response = await fetch(
            `${API_BASE_URL}${endpoint}`,
            requestOptions
        );

        if (!response.ok) {
            throw new Error(
                `SQL API error: ${response.status}`
            );
        }

        const result = await response.text();

        actionContainer.remove();

        addMessage(
            result || "No response received from the SQL operation.",
            "ai"
        );

        confirmationPending = false;

        console.log(
            isConfirmation
                ? "SQL confirmation processed."
                : "SQL cancellation processed."
        );

        await loadChatHistory();

    } catch (error) {

        console.error(
            "SQL confirmation error:",
            error
        );

        addMessage(
            `Unable to process the SQL operation: ${error.message}`,
            "ai"
        );

        if (confirmButton) {
            confirmButton.disabled = false;
        }

        if (cancelButton) {
            cancelButton.disabled = false;
        }

    } finally {

        sqlActionInProgress = false;
    }
}

// ==========================================
// 9. SEND BUTTON CLICK
// ==========================================

if (sendButton) {
    sendButton.addEventListener("click", sendMessage);
}

// ==========================================
// 10. ENTER KEY FUNCTIONALITY
// ==========================================

if (messageInput) {

    messageInput.addEventListener("keydown", (event) => {

        if (
            event.key === "Enter" &&
            !event.shiftKey
        ) {

            event.preventDefault();

            sendMessage();
        }
    });
}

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
// 12. POSTGRESQL CHAT HISTORY
// ==========================================

// Fetch latest conversations from Spring Boot.

async function loadChatHistory() {

    if (!chatHistoryList) {
        return;
    }

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/chat-history`,
            {
                cache: "no-store"
            }
        );

        if (!response.ok) {
            throw new Error(
                `Unable to load chat history: ${response.status}`
            );
        }

        const history = await response.json();

        renderChatHistory(
            Array.isArray(history) ? history : []
        );

    } catch (error) {

        console.error(
            "Chat history loading error:",
            error
        );

        chatHistoryList.innerHTML = "";

        const errorMessage =
            document.createElement("p");

        errorMessage.className =
            "database-placeholder";

        errorMessage.textContent =
            "Unable to load chat history. Please try again.";

        chatHistoryList.appendChild(errorMessage);
    }
}

// ==========================================
// RENDER CHAT HISTORY
// ==========================================

function renderChatHistory(history) {

    if (!chatHistoryList) {
        return;
    }

    chatHistoryList.innerHTML = "";

    if (!history.length) {

        const empty =
            document.createElement("p");

        empty.className = "database-placeholder";

        empty.textContent = "No conversations yet.";

        chatHistoryList.appendChild(empty);

        return;
    }

    history.forEach(conversation => {

        const button =
            document.createElement("button");

        button.type = "button";
        button.className = "history-item";

        button.textContent =
            conversation.title || "Conversation";

        button.title =
            conversation.title || "Conversation";

        if (
            currentConversationId &&
            conversation.id === currentConversationId
        ) {
            button.classList.add("active");
        }

        button.addEventListener("click", () => {

            openSavedConversation(
                conversation.id
            );
        });

        chatHistoryList.appendChild(button);
    });
}

// ==========================================
// OPEN SAVED CONVERSATION
// ==========================================

async function openSavedConversation(conversationId) {

    if (!conversationId) {
        return;
    }

    if (
        chatRequestInProgress ||
        sqlActionInProgress
    ) {
        return;
    }

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/chat-history/${conversationId}/messages`,
            {
                cache: "no-store"
            }
        );

        if (!response.ok) {
            throw new Error(
                `Unable to load conversation: ${response.status}`
            );
        }

        const messages = await response.json();

        const historyResponse = await fetch(
            `${API_BASE_URL}/api/chat-history`,
            {
                cache: "no-store"
            }
        );

        if (!historyResponse.ok) {
            throw new Error(
                "Unable to retrieve conversation details."
            );
        }

        const history = await historyResponse.json();

        const selectedConversation = history.find(
            item => item.id === conversationId
        );

        if (!selectedConversation) {
            throw new Error(
                "Conversation not found in recent history."
            );
        }

        showChatView();

        chatArea.classList.add("chat-started");

        chatMessages.innerHTML = "";

        welcomeSection.style.display = "none";

        currentConversationId =
            selectedConversation.id;

        currentSessionId =
            selectedConversation.adkSessionId;

        currentHistoryId =
            selectedConversation.id;

        conversationStartedAt =
            selectedConversation.updatedAt || null;

        confirmationPending = false;

        currentConversation = [];

        messages.forEach(message => {

            const sender =
                message.role === "USER"
                    ? "user"
                    : "ai";

            const content =
                message.content || "";

            currentConversation.push({
                sender: sender,
                message: content,
                time: message.createdAt
            });

            addMessage(
                content,
                sender,
                { skipHistory: true }
            );
        });

        closeSidebarSections();

        renderChatHistory(history);

        messageInput.focus();

    } catch (error) {

        console.error(
            "Conversation loading error:",
            error
        );

        addMessage(
            "Unable to load this conversation. Please try again.",
            "ai"
        );
    }
}

// ==========================================
// 13. SIDEBAR SECTION MANAGEMENT
// ==========================================

function closeSidebarSections() {

    if (chatHistoryContainer) {
        chatHistoryContainer.setAttribute(
            "hidden",
            ""
        );
    }

    if (chatHistoryButton) {

        chatHistoryButton.setAttribute(
            "aria-expanded",
            "false"
        );

        chatHistoryButton.classList.remove("active");
    }

    if (databaseListContainer) {
        databaseListContainer.style.display = "none";
    }

    if (databasesButton) {
        databasesButton.classList.remove("active");
    }

    if (settingsSubmenu) {
        settingsSubmenu.classList.remove(
            "settings-submenu-open"
        );
    }

    if (settingsButton) {
        settingsButton.setAttribute(
            "aria-expanded",
            "false"
        );
    }
}

// ==========================================
// 14. CHAT HISTORY SIDEBAR BUTTON
// ==========================================

if (chatHistoryButton && chatHistoryContainer) {

    chatHistoryButton.addEventListener("click", () => {

        const open =
            chatHistoryContainer.hasAttribute("hidden");

        closeSidebarSections();

        if (open) {
            chatHistoryContainer.removeAttribute("hidden");
        } else {
            chatHistoryContainer.setAttribute("hidden", "");
        }

        chatHistoryButton.classList.toggle(
            "active",
            open
        );

        chatHistoryButton.setAttribute(
            "aria-expanded",
            String(open)
        );

        if (open) {
            loadChatHistory();
        }
    });
}

// ==========================================
// 15. INITIAL CHAT HISTORY LOAD
// ==========================================

loadChatHistory();

// ==========================================
// 16. NEW CHAT FUNCTIONALITY
// ==========================================

if (newChatButton) {

    newChatButton.addEventListener("click", () => {

        showChatView();

        chatMessages.innerHTML = "";

        chatArea.classList.remove("chat-started");

        currentConversation = [];

        conversationStartedAt = null;
        currentHistoryId = null;

        closeSidebarSections();

        welcomeSection.style.display = "flex";

        messageInput.value = "";

        hideLoadingMessage();

        currentSessionId = null;
        currentConversationId = null;

        confirmationPending = false;

        chatRequestInProgress = false;
        sqlActionInProgress = false;

        loadChatHistory();
    });
}

// ==========================================
// 17. SIDEBAR MENU
// ==========================================

if (menuButton && sidebar) {

    menuButton.addEventListener("click", () => {

        sidebar.classList.toggle("sidebar-hidden");
    });
}

// ==========================================
// 18. LOAD DATABASES
// ==========================================

if (databasesButton && databaseListContainer && databaseList) {

    databasesButton.addEventListener("click", async () => {

        const wasOpen =
            window.getComputedStyle(
                databaseListContainer
            ).display !== "none";

        closeSidebarSections();

        if (wasOpen) {
            return;
        }

        databaseListContainer.style.display = "block";

        databasesButton.classList.add("active");

        if (databaseList.dataset.loaded === "true") {
            return;
        }

        databaseList.innerHTML = "";

        const loadingMessage =
            document.createElement("p");

        loadingMessage.classList.add(
            "database-placeholder"
        );

        loadingMessage.textContent =
            "Loading databases...";

        databaseList.appendChild(loadingMessage);

        databasesButton.disabled = true;

        try {

            const response = await fetch(
                `${API_BASE_URL}/api/databases`
            );

            if (!response.ok) {
                throw new Error(
                    `API error: ${response.status}`
                );
            }

            const databases = await response.json();

            console.log(
                "Available databases:",
                databases
            );

            databaseList.innerHTML = "";

            if (
                !Array.isArray(databases) ||
                databases.length === 0
            ) {

                databaseList.dataset.loaded = "true";

                const emptyMessage =
                    document.createElement("p");

                emptyMessage.classList.add(
                    "database-placeholder"
                );

                emptyMessage.textContent =
                    "No databases found.";

                databaseList.appendChild(emptyMessage);

                return;
            }

            databaseList.dataset.loaded = "true";

            databases.forEach(database => {

                const databaseName =
                    typeof database === "string"
                        ? database
                        : database["datname"] ||
                        database["database_name"] ||
                        database["name"] ||
                        database["databaseName"];

                if (!databaseName) {
                    return;
                }

                const databaseItem =
                    document.createElement("button");

                databaseItem.classList.add(
                    "database-item"
                );

                databaseItem.type = "button";

                const icon =
                    document.createElement("span");

                icon.classList.add(
                    "database-item-icon"
                );

                icon.textContent = "🗄️";

                const name =
                    document.createElement("span");

                name.classList.add(
                    "database-item-name"
                );

                name.textContent = databaseName;

                databaseItem.appendChild(icon);
                databaseItem.appendChild(name);

                databaseItem.addEventListener(
                    "click",
                    async () => {

                        document.querySelectorAll(
                            ".database-item"
                        ).forEach(item => {
                            item.classList.remove("active");
                        });

                        databaseItem.classList.add("active");

                        await openDatabase(databaseName);
                    }
                );

                databaseList.appendChild(databaseItem);
            });

        } catch (error) {

            console.error(
                "Database loading error:",
                error
            );

            databaseList.dataset.loaded = "false";

            databaseList.innerHTML = "";

            const errorMessage =
                document.createElement("p");

            errorMessage.classList.add(
                "database-placeholder"
            );

            errorMessage.textContent =
                "Unable to load databases. Please try again.";

            databaseList.appendChild(errorMessage);

        } finally {

            databasesButton.disabled = false;
        }
    });
}

// ==========================================
// 19. OPEN SELECTED DATABASE
// ==========================================

async function openDatabase(databaseName) {

    selectedDatabase = databaseName;

    selectedTable = null;

    currentPage = 0;
    totalRows = 0;
    totalPages = 0;

    showDatabaseBrowser();

    browserTitle.textContent = databaseName;

    browserSubtitle.textContent =
        "Database Explorer";

    tableList.innerHTML = "";

    const loadingMessage =
        document.createElement("p");

    loadingMessage.classList.add("browser-loading");

    loadingMessage.textContent = "Loading tables...";

    tableList.appendChild(loadingMessage);

    selectedTableName.textContent =
        "No table selected";

    tableRecordCount.textContent =
        "Select a table to view records.";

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
            throw new Error(
                `Unable to load tables: ${response.status}`
            );
        }

        const tables = await response.json();

        tableList.innerHTML = "";

        if (
            !Array.isArray(tables) ||
            tables.length === 0
        ) {

            showTableListMessage(
                "No tables found in this database."
            );

            return;
        }

        tables.forEach(table => {

            const tableName =
                typeof table === "string"
                    ? table
                    : table["tableName"] ||
                    table["table_name"] ||
                    table["name"];

            if (!tableName) {
                return;
            }

            const tableButton =
                document.createElement("button");

            tableButton.type = "button";

            tableButton.classList.add(
                "table-list-item"
            );

            const icon =
                document.createElement("span");

            icon.classList.add(
                "table-list-item-icon"
            );

            icon.textContent = "▦";

            const name =
                document.createElement("span");

            name.textContent = tableName;

            tableButton.appendChild(icon);
            tableButton.appendChild(name);

            tableButton.addEventListener(
                "click",
                async () => {

                    document.querySelectorAll(
                        ".table-list-item"
                    ).forEach(item => {
                        item.classList.remove("active");
                    });

                    tableButton.classList.add("active");

                    await openTable(tableName, 0);
                }
            );

            tableList.appendChild(tableButton);
        });

    } catch (error) {

        console.error(
            "Table loading error:",
            error
        );

        showTableListMessage(
            "Unable to load tables. Check the backend API."
        );
    }
}

// ==========================================
// 20. SHOW TABLE LIST MESSAGE
// ==========================================

function showTableListMessage(message) {

    tableList.innerHTML = "";

    const messageElement =
        document.createElement("p");

    messageElement.classList.add(
        "browser-empty-state"
    );

    messageElement.textContent = message;

    tableList.appendChild(messageElement);
}

// ==========================================
// 21. OPEN TABLE AND LOAD RECORDS
// ==========================================

async function openTable(tableName, page = 0) {

    if (!selectedDatabase) {
        return;
    }

    selectedTable = tableName;

    currentPage = page;

    selectedTableName.textContent = tableName;

    tableRecordCount.textContent =
        "Loading records...";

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
            throw new Error(
                `Unable to load table data: ${response.status}`
            );
        }

        const tableData = await response.json();

        renderTableData(tableData);

    } catch (error) {

        console.error(
            "Table data error:",
            error
        );

        tableRecordCount.textContent =
            "Unable to load records.";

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
// 22. RENDER TABLE DATA
// ==========================================

function renderTableData(tableData) {

    const columns =
        Array.isArray(tableData.columns)
            ? tableData.columns
            : [];

    const rows =
        Array.isArray(tableData.rows)
            ? tableData.rows
            : [];

    totalRows = Number(tableData.totalRows || 0);

    totalPages = Math.ceil(
        totalRows / pageSize
    );

    if (tableData.page !== undefined) {
        currentPage = Number(tableData.page);
    }

    tableRecordCount.textContent =
        `${totalRows} records`;

    dataGrid.innerHTML = "";

    // ==========================================
    // TABLE HEADER
    // ==========================================

    const thead =
        document.createElement("thead");

    const headerRow =
        document.createElement("tr");

    const numberHeader =
        document.createElement("th");

    numberHeader.textContent = "#";

    headerRow.appendChild(numberHeader);

    columns.forEach(column => {

        const th =
            document.createElement("th");

        const columnName =
            column["name"] ||
            column["columnName"] ||
            column["column_name"];

        const columnType =
            column["type"] ||
            column["dataType"] ||
            column["data_type"] ||
            "Unknown";

        const isPrimaryKey =
            column["primaryKey"] === true ||
            column["primary_key"] === true;

        const nameElement =
            document.createElement("div");

        nameElement.textContent =
            columnName || "Column";

        const typeElement =
            document.createElement("div");

        typeElement.classList.add("column-type");

        typeElement.textContent =
            `${columnType}${isPrimaryKey
                ? " • PRIMARY KEY"
                : ""}`;

        th.appendChild(nameElement);
        th.appendChild(typeElement);

        headerRow.appendChild(th);
    });

    thead.appendChild(headerRow);

    dataGrid.appendChild(thead);

    // ==========================================
    // TABLE BODY
    // ==========================================

    const tbody =
        document.createElement("tbody");

    if (rows.length === 0) {

        const emptyRow =
            document.createElement("tr");

        const emptyCell =
            document.createElement("td");

        emptyCell.colSpan =
            Math.max(columns.length + 1, 1);

        emptyCell.classList.add(
            "browser-empty-state"
        );

        emptyCell.textContent =
            "No records found in this table.";

        emptyRow.appendChild(emptyCell);

        tbody.appendChild(emptyRow);

    } else {

        rows.forEach((row, index) => {

            const tr =
                document.createElement("tr");

            const numberCell =
                document.createElement("td");

            numberCell.textContent =
                String(
                    currentPage * pageSize + index + 1
                );

            tr.appendChild(numberCell);

            columns.forEach((column, columnIndex) => {

                const td =
                    document.createElement("td");

                const columnName =
                    column["name"] ||
                    column["columnName"] ||
                    column["column_name"];

                let value;

                if (Array.isArray(row)) {

                    value = row[columnIndex];

                } else if (
                    row &&
                    typeof row === "object"
                ) {

                    value = row[columnName];

                } else {

                    value = row;
                }

                if (
                    value === null ||
                    value === undefined
                ) {

                    td.textContent = "NULL";

                    td.classList.add("column-type");

                } else if (typeof value === "object") {

                    td.textContent =
                        JSON.stringify(value);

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
// 23. PAGINATION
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

if (previousPageButton) {

    previousPageButton.addEventListener(
        "click",
        async () => {

            if (
                currentPage > 0 &&
                selectedTable
            ) {

                await openTable(
                    selectedTable,
                    currentPage - 1
                );
            }
        }
    );
}

if (nextPageButton) {

    nextPageButton.addEventListener(
        "click",
        async () => {

            if (
                currentPage < totalPages - 1 &&
                selectedTable
            ) {

                await openTable(
                    selectedTable,
                    currentPage + 1
                );
            }
        }
    );
}

// ==========================================
// 24. REFRESH SELECTED TABLE
// ==========================================

if (refreshTableButton) {

    refreshTableButton.addEventListener(
        "click",
        async () => {

            if (selectedTable) {

                await openTable(
                    selectedTable,
                    currentPage
                );

            } else if (selectedDatabase) {

                await openDatabase(selectedDatabase);
            }
        }
    );
}

// ==========================================
// 25. BACK TO CHAT
// ==========================================

if (backToChatButton) {

    backToChatButton.addEventListener(
        "click",
        () => {
            showChatView();
        }
    );
}

// ==========================================
// 26. SETTINGS MENU
// ==========================================

if (settingsButton && settingsSubmenu) {

    settingsButton.addEventListener("click", () => {

        const shouldOpen =
            !settingsSubmenu.classList.contains(
                "settings-submenu-open"
            );

        closeSidebarSections();

        settingsSubmenu.classList.toggle(
            "settings-submenu-open",
            shouldOpen
        );

        settingsButton.setAttribute(
            "aria-expanded",
            String(shouldOpen)
        );
    });
}

// ==========================================
// 27. DATABASE CONNECTION STATUS
// ==========================================

function updateDatabaseConnectionStatus(connected) {

    const statusElement =
        document.getElementById(
            "databaseConnectionStatus"
        );

    const dotElement =
        document.getElementById(
            "databaseConnectionDot"
        );

    if (!statusElement || !dotElement) {
        return;
    }

    statusElement.textContent =
        connected
            ? "● Connected"
            : "● Disconnected";

    statusElement.classList.toggle(
        "connected-status",
        connected
    );

    statusElement.classList.toggle(
        "disconnected-status",
        !connected
    );

    dotElement.classList.toggle(
        "connected-dot",
        connected
    );

    dotElement.classList.toggle(
        "disconnected-dot",
        !connected
    );

    dotElement.setAttribute(
        "aria-label",
        connected
            ? "Database connected"
            : "Database disconnected"
    );
}

// ==========================================
// 28. GET DATABASE CONNECTION STATE
// ==========================================

function getConnectionState(databaseInfo) {

    if (typeof databaseInfo === "boolean") {
        return databaseInfo;
    }

    if (typeof databaseInfo === "string") {

        const value =
            databaseInfo.trim().toLowerCase();

        if (
            /disconnected|not connected|failed|error|down|offline/.test(value)
        ) {
            return false;
        }

        if (
            /connected|success|online|active|\bup\b/.test(value)
        ) {
            return true;
        }

        return false;
    }

    if (
        !databaseInfo ||
        typeof databaseInfo !== "object"
    ) {
        return false;
    }

    const booleanFields = [
        "connected",
        "isConnected",
        "connectionSuccessful",
        "success"
    ];

    for (const field of booleanFields) {

        if (
            typeof databaseInfo[field] === "boolean"
        ) {
            return databaseInfo[field];
        }
    }

    const statusFields = [
        databaseInfo.status,
        databaseInfo.connectionStatus,
        databaseInfo.state,
        databaseInfo.message
    ];

    for (const field of statusFields) {

        if (typeof field !== "string") {
            continue;
        }

        const value = field.trim().toLowerCase();

        if (
            /disconnected|not connected|failed|error|down|offline/.test(value)
        ) {
            return false;
        }

        if (
            /connected|success|online|active|\bup\b/.test(value)
        ) {
            return true;
        }
    }

    return true;
}

// ==========================================
// 29. CHECK DATABASE CONNECTION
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
                `Database connection check failed: ${response.status}`
            );
        }

        const responseText = await response.text();

        let databaseInfo = responseText;

        if (responseText) {

            try {

                databaseInfo = JSON.parse(responseText);

            } catch (parseError) {

                // Plain-text response is also supported.
            }
        }

        console.log(
            "Database connection response:",
            databaseInfo
        );

        const connected =
            getConnectionState(databaseInfo);

        updateDatabaseConnectionStatus(connected);

        return databaseInfo;

    } catch (error) {

        console.error(
            "Database connection error:",
            error
        );

        updateDatabaseConnectionStatus(false);

        return null;
    }
}

// ==========================================
// 30. INITIALIZE APPLICATION
// ==========================================

checkDatabaseConnection();
