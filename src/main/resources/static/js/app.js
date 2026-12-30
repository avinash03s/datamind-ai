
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

// File attachment elements
const fileInput = document.getElementById("fileInput");
const attachButton = document.getElementById("attachButton");
const attachmentPreview =
    document.getElementById("attachmentPreview");
const uploadStatus = document.getElementById("uploadStatus");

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

// ==========================================
// FILE UPLOAD CONFIGURATION
// ==========================================

let pendingImageAttachments = [];

// Track all uploaded attachments for removal.
let uploadedAttachments = [];

let uploadInProgress = false;

const MAX_DOCUMENT_SIZE = 25 * 1024 * 1024;
const MAX_IMAGE_SIZE = 10 * 1024 * 1024;
const MAX_IMAGES_PER_MESSAGE = 4;
const MAX_TOTAL_IMAGE_SIZE = 15 * 1024 * 1024;

const ALLOWED_EXTENSIONS = [
    "pdf", "doc", "docx", "xls", "xlsx",
    "ppt", "pptx", "csv", "sql", "json",
    "xml", "txt", "png", "jpg", "jpeg", "webp"
];

const IMAGE_EXTENSIONS = [
    "png", "jpg", "jpeg", "webp"
];

// ==========================================
// DATABASE BROWSER STATE
// ==========================================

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

// Safely create formatted AI responses without executing HTML or scripts.
function renderMarkdown(container, markdown) {

    const text = String(markdown || "").replace(/\r\n/g, "\n");
    const lines = text.split("\n");

    let index = 0;

    function appendInline(parent, content) {

        const pattern = /(`[^`]+`|\*\*[\s\S]+?\*\*|__[\s\S]+?__|\*[^*\n]+\*|_[^_\n]+_|~~[\s\S]+?~~)/g;

        let lastIndex = 0;
        let match;

        while ((match = pattern.exec(content)) !== null) {

            parent.appendChild(
                document.createTextNode(content.slice(lastIndex, match.index))
            );

            const token = match[0];
            let element;

            if (token.startsWith("`")) {
                element = document.createElement("code");
                element.textContent = token.slice(1, -1);
            } else if (token.startsWith("**") || token.startsWith("__")) {
                element = document.createElement("strong");
                element.textContent = token.slice(2, -2);
            } else if (token.startsWith("~~")) {
                element = document.createElement("del");
                element.textContent = token.slice(2, -2);
            } else {
                element = document.createElement("em");
                element.textContent = token.slice(1, -1);
            }

            parent.appendChild(element);
            lastIndex = pattern.lastIndex;
        }

        parent.appendChild(
            document.createTextNode(content.slice(lastIndex))
        );
    }

    function isTableRow(line) {
        return line.includes("|") && line.trim().startsWith("|");
    }

    function isTableSeparator(line) {
        return /^\s*\|?[\s:|-]+\|?\s*$/.test(line) && line.includes("-");
    }

    function getTableCells(line) {
        return line.trim()
            .replace(/^\|/, "")
            .replace(/\|$/, "")
            .split("|")
            .map(cell => cell.trim());
    }

    while (index < lines.length) {

        const line = lines[index];

        if (!line.trim()) {
            index++;
            continue;
        }

        // Code blocks
        if (line.trim().startsWith("```")) {

            const language = line.trim().slice(3).trim();
            const codeLines = [];

            index++;

            while (
                index < lines.length &&
                !lines[index].trim().startsWith("```")
            ) {
                codeLines.push(lines[index]);
                index++;
            }

            if (index < lines.length) {
                index++;
            }

            const wrapper = document.createElement("div");
            wrapper.className = "markdown-code-block";

            const header = document.createElement("div");
            header.className = "markdown-code-header";

            const languageLabel = document.createElement("span");
            languageLabel.textContent = language || "Code";

            const copyButton = document.createElement("button");
            copyButton.type = "button";
            copyButton.className = "code-copy-button";
            copyButton.textContent = "Copy";

            const pre = document.createElement("pre");
            const code = document.createElement("code");

            code.textContent = codeLines.join("\n");

            if (language) {
                code.className = `language-${language}`;
            }

            copyButton.addEventListener("click", async () => {
                try {
                    await navigator.clipboard.writeText(code.textContent);
                    copyButton.textContent = "Copied!";
                    setTimeout(() => {
                        copyButton.textContent = "Copy";
                    }, 1500);
                } catch (error) {
                    copyButton.textContent = "Copy failed";
                }
            });

            header.appendChild(languageLabel);
            header.appendChild(copyButton);
            pre.appendChild(code);
            wrapper.appendChild(header);
            wrapper.appendChild(pre);
            container.appendChild(wrapper);

            continue;
        }

        // Markdown tables
        if (
            isTableRow(line) &&
            index + 1 < lines.length &&
            isTableSeparator(lines[index + 1])
        ) {

            const headers = getTableCells(line);
            const table = document.createElement("table");
            table.className = "markdown-table";

            const thead = document.createElement("thead");
            const headerRow = document.createElement("tr");

            headers.forEach(value => {
                const th = document.createElement("th");
                appendInline(th, value);
                headerRow.appendChild(th);
            });

            thead.appendChild(headerRow);
            table.appendChild(thead);

            index += 2;

            const tbody = document.createElement("tbody");

            while (index < lines.length && isTableRow(lines[index])) {

                const cells = getTableCells(lines[index]);
                const row = document.createElement("tr");

                headers.forEach((header, cellIndex) => {

                    const td = document.createElement("td");

                    appendInline(td, cells[cellIndex] || "");

                    row.appendChild(td);
                });

                tbody.appendChild(row);
                index++;
            }

            table.appendChild(tbody);

            const tableWrapper = document.createElement("div");
            tableWrapper.className = "markdown-table-wrapper";
            tableWrapper.appendChild(table);

            container.appendChild(tableWrapper);

            continue;
        }

        // Headings
        const heading = line.match(/^(#{1,6})\s+(.+)$/);

        if (heading) {

            const element = document.createElement(
                `h${Math.min(heading[1].length, 4)}`
            );

            appendInline(element, heading[2]);

            container.appendChild(element);
            index++;

            continue;
        }

        // Bullet lists
        if (/^\s*[-*+]\s+/.test(line)) {

            const list = document.createElement("ul");

            while (
                index < lines.length &&
                /^\s*[-*+]\s+/.test(lines[index])
            ) {

                const item = document.createElement("li");

                appendInline(
                    item,
                    lines[index].replace(/^\s*[-*+]\s+/, "")
                );

                list.appendChild(item);
                index++;
            }

            container.appendChild(list);

            continue;
        }

        // Numbered lists
        if (/^\s*\d+[.)]\s+/.test(line)) {

            const list = document.createElement("ol");

            while (
                index < lines.length &&
                /^\s*\d+[.)]\s+/.test(lines[index])
            ) {

                const item = document.createElement("li");

                appendInline(
                    item,
                    lines[index].replace(/^\s*\d+[.)]\s+/, "")
                );

                list.appendChild(item);
                index++;
            }

            container.appendChild(list);

            continue;
        }

        // Normal paragraphs
        const paragraph = document.createElement("p");

        appendInline(paragraph, line);

        container.appendChild(paragraph);
        index++;
    }
}

function addMessage(message, sender, options = {}) {

    const messageElement = document.createElement("div");

    messageElement.classList.add(
        "chat-message",
        sender === "user" ? "user-message" : "ai-message"
    );

    if (sender === "ai") {
        messageElement.classList.add("markdown-content");
        renderMarkdown(messageElement, message);
    } else {
        messageElement.textContent = String(message);
    }

    chatMessages.appendChild(messageElement);

    requestAnimationFrame(() => {
        chatMessages.scrollTo({
            top: chatMessages.scrollHeight,
            behavior: "smooth"
        });
    });

    if (!options.skipHistory && (sender === "user" || sender === "ai")) {

        if (!conversationStartedAt) {
            conversationStartedAt = new Date().toISOString();
        }

        if (!currentHistoryId) {
            currentHistoryId = currentSessionId || conversationStartedAt;
        }

        currentConversation.push({
            sender,
            message: String(message),
            time: new Date().toISOString()
        });
    }

    return messageElement;
}

// ==========================================
// 5. LOADING MESSAGE
// ==========================================

function showLoadingMessage() {

    const indicator = document.getElementById("aiTypingIndicator");

    if (indicator) {
        indicator.classList.add("is-visible", "is-processing");
    }

    return indicator;
}

function hideLoadingMessage() {

    const indicator = document.getElementById("aiTypingIndicator");

    if (indicator) {
        indicator.classList.remove("is-visible", "is-processing");
    }
}

// ==========================================
// 6. INITIALIZE CONVERSATION
// ==========================================

// Create the conversation before uploading the first file.
async function ensureConversationStarted() {

    if (currentConversationId && currentSessionId) {
        return;
    }

    const response = await fetch(
        `${API_BASE_URL}/api/agent/conversation`,
        {
            method: "POST"
        }
    );

    if (!response.ok) {
        throw new Error(
            `Unable to initialize conversation: ${response.status}`
        );
    }

    const data = await response.json();

    if (!data.conversationId || !data.sessionId) {
        throw new Error("Conversation initialization returned incomplete IDs.");
    }

    currentConversationId = data.conversationId;
    currentSessionId = data.sessionId;
    currentHistoryId = data.conversationId;

    conversationStartedAt = new Date().toISOString();

    await loadChatHistory();
}

// ==========================================
// 7. FILE ATTACHMENT UI
// ==========================================

attachButton.addEventListener("click", () => {

    if (uploadInProgress || chatRequestInProgress) {
        return;
    }

    fileInput.click();
});

function getFileExtension(fileName) {

    const parts = fileName.split(".");

    return parts.length > 1
        ? parts.pop().toLowerCase()
        : "";
}

function isImageFile(file) {

    return IMAGE_EXTENSIONS.includes(
        getFileExtension(file.name)
    );
}

function getTotalPendingImageSize() {

    return pendingImageAttachments.reduce(
        (total, attachment) => total + attachment.sizeBytes,
        0
    );
}

function showUploadStatus(message, isError = false) {

    if (!uploadStatus) {
        return;
    }

    uploadStatus.textContent = message;

    uploadStatus.classList.toggle("failed", isError);
}

// Create a preview with a remove button for every attachment.
function createAttachmentPreview(file) {

    const item = document.createElement("div");

    item.className = "attachment-item";

    const icon = document.createElement("span");

    icon.className = "attachment-file-icon";
    icon.textContent = isImageFile(file) ? "🖼️" : "📄";

    const info = document.createElement("div");

    info.className = "attachment-file-info";

    const name = document.createElement("span");

    name.className = "attachment-file-name";
    name.textContent = file.name;
    name.title = file.name;

    const size = document.createElement("span");

    size.className = "attachment-file-size";
    size.textContent = formatFileSize(file.size);

    const status = document.createElement("span");

    status.className = "attachment-status";
    status.textContent = "Uploading...";

    const removeButton = document.createElement("button");

    removeButton.type = "button";
    removeButton.className = "attachment-remove-button";
    removeButton.textContent = "×";
    removeButton.title = "Remove attachment";
    removeButton.setAttribute(
        "aria-label",
        `Remove ${file.name}`
    );

    info.appendChild(name);
    info.appendChild(size);
    info.appendChild(status);

    item.appendChild(icon);
    item.appendChild(info);
    item.appendChild(removeButton);

    attachmentPreview.appendChild(item);

    return {
        item,
        status,
        removeButton
    };
}

function formatFileSize(bytes) {

    if (bytes < 1024) {
        return `${bytes} B`;
    }

    if (bytes < 1024 * 1024) {
        return `${(bytes / 1024).toFixed(1)} KB`;
    }

    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

// ==========================================
// 8. VALIDATE AND UPLOAD FILES
// ==========================================

fileInput.addEventListener("change", async () => {

    const files = Array.from(fileInput.files || []);

    fileInput.value = "";

    if (!files.length) {
        return;
    }

    if (uploadInProgress || chatRequestInProgress) {
        showUploadStatus("Please wait until the current operation finishes.", true);
        return;
    }

    uploadInProgress = true;
    attachButton.disabled = true;

    try {

        await ensureConversationStarted();

        for (const file of files) {

            const extension = getFileExtension(file.name);

            if (!ALLOWED_EXTENSIONS.includes(extension)) {
                showUploadStatus(
                    `Unsupported file type: ${file.name}`,
                    true
                );
                continue;
            }

            if (file.size <= 0) {
                showUploadStatus(
                    `${file.name} is empty.`,
                    true
                );
                continue;
            }

            const imageFile = isImageFile(file);

            if (imageFile && file.size > MAX_IMAGE_SIZE) {
                showUploadStatus(
                    `${file.name} exceeds the 10 MB image limit.`,
                    true
                );
                continue;
            }

            if (!imageFile && file.size > MAX_DOCUMENT_SIZE) {
                showUploadStatus(
                    `${file.name} exceeds the 25 MB file limit.`,
                    true
                );
                continue;
            }

            if (imageFile) {

                if (pendingImageAttachments.length >= MAX_IMAGES_PER_MESSAGE) {
                    showUploadStatus(
                        "Maximum 4 images are allowed per message.",
                        true
                    );
                    continue;
                }

                if (
                    getTotalPendingImageSize() + file.size >
                    MAX_TOTAL_IMAGE_SIZE
                ) {
                    showUploadStatus(
                        "Total image size cannot exceed 15 MB per message.",
                        true
                    );
                    continue;
                }
            }

            await uploadSingleFile(file);
        }

    } catch (error) {

        console.error("File upload error:", error);

        showUploadStatus(
            error.message || "Unable to upload files.",
            true
        );

    } finally {

        uploadInProgress = false;
        attachButton.disabled = false;
    }
});

// ==========================================
// PASTE IMAGE AND DOCUMENT FROM CLIPBOARD
// ==========================================

// Reuse the existing file upload flow for clipboard files.
messageInput.addEventListener("paste", (event) => {

    const clipboardData = event.clipboardData;

    if (!clipboardData) {
        return;
    }

    // Normal text copy-paste should continue working.
    const clipboardFiles = Array.from(clipboardData.files || []);

    const clipboardItems = Array.from(
        clipboardData.items || []
    );

    // Some browsers expose pasted files through items instead of files.
    const itemFiles = clipboardItems
        .filter(item => item.kind === "file")
        .map(item => item.getAsFile())
        .filter(Boolean);

    const pastedFiles = [
        ...clipboardFiles,
        ...itemFiles
    ];

    // Remove duplicate file references.
    const uniqueFiles = pastedFiles.filter(
        (file, index, files) =>
            files.findIndex(existing =>
                existing === file ||
                (
                    existing.name === file.name &&
                    existing.size === file.size &&
                    existing.type === file.type
                )
            ) === index
    );

    if (uniqueFiles.length === 0) {
        return;
    }

    event.preventDefault();

    if (uploadInProgress || chatRequestInProgress) {
        showUploadStatus(
            "Please wait until the current operation finishes.",
            true
        );
        return;
    }

    const transfer = new DataTransfer();

    uniqueFiles.forEach((file, index) => {

        let uploadFile = file;

        // Clipboard screenshots may not have a filename.
        if (!file.name && file.type.startsWith("image/")) {

            const extension = file.type.split("/")[1] || "png";

            uploadFile = new File(
                [file],
                `pasted-screenshot-${Date.now()}-${index + 1}.${extension}`,
                { type: file.type }
            );
        }

        transfer.items.add(uploadFile);
    });

    // Existing change handler performs validation and backend upload.
    fileInput.files = transfer.files;

    fileInput.dispatchEvent(
        new Event("change", { bubbles: true })
    );
});

// ==========================================
// 9. UPLOAD SINGLE FILE TO BACKEND
// ==========================================

async function uploadSingleFile(file) {

    const preview = createAttachmentPreview(file);

    const formData = new FormData();

    formData.append("conversationId", currentConversationId);
    formData.append("sessionId", currentSessionId);
    formData.append("file", file);

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/agent/files/upload`,
            {
                method: "POST",
                body: formData
            }
        );

        const responseText = await response.text();

        let data = {};

        if (responseText) {

            try {
                data = JSON.parse(responseText);
            } catch (error) {
                throw new Error(responseText);
            }
        }

        if (!response.ok) {
            throw new Error(
                data.message || data.error || `Upload failed: ${response.status}`
            );
        }

        if (!data.attachmentId) {
            throw new Error("Upload response did not contain an attachment ID.");
        }

        const status = String(data.status || "").toUpperCase();

        // Keep the uploaded attachment available for removal.
        const attachment = {
            attachmentId: data.attachmentId,
            conversationId: data.conversationId || currentConversationId,
            fileName: file.name,
            sizeBytes: file.size,
            isImage: isImageFile(file),
            previewElement: preview.item,
            statusElement: preview.status,
            removeButton: preview.removeButton
        };

        uploadedAttachments.push(attachment);

        if (status !== "READY") {

            preview.status.textContent = status || "Processing failed";
            preview.status.classList.add("failed");

            showUploadStatus(
                `${file.name}: ${status || "Upload not ready"}`,
                true
            );

        } else {

            preview.status.textContent = "Uploaded";

            // Images are included in the next chat request.
            // Documents are loaded automatically by FileContextService.
            if (isImageFile(file)) {

                pendingImageAttachments.push({
                    attachmentId: data.attachmentId,
                    fileName: file.name,
                    sizeBytes: file.size
                });
            }

            showUploadStatus(`${file.name} uploaded successfully.`);
        }

        // Remove button becomes active after upload finishes.
        preview.removeButton.addEventListener("click", () => {
            deleteUploadedAttachment(attachment);
        });

    } catch (error) {

        preview.status.textContent = "Failed";
        preview.status.classList.add("failed");

        showUploadStatus(
            `${file.name}: ${error.message}`,
            true
        );

        console.error("File upload failed:", error);
    }
}

// ==========================================
// REMOVE UPLOADED ATTACHMENT
// ==========================================

async function deleteUploadedAttachment(attachment) {

    if (!attachment || !attachment.attachmentId) {
        return;
    }

    if (uploadInProgress || chatRequestInProgress || sqlActionInProgress) {
        showUploadStatus(
            "Please wait until the current operation finishes.",
            true
        );
        return;
    }

    // Prevent deleting an attachment from another conversation.
    if (
        !currentConversationId ||
        currentConversationId !== attachment.conversationId
    ) {

        showUploadStatus(
            "This attachment does not belong to the current conversation.",
            true
        );

        return;
    }

    const removeButton = attachment.removeButton;

    removeButton.disabled = true;
    removeButton.textContent = "...";

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/agent/files/` +
            `${encodeURIComponent(attachment.attachmentId)}` +
            `?conversationId=${encodeURIComponent(currentConversationId)}`,
            {
                method: "DELETE"
            }
        );

        if (!response.ok) {

            const errorText = await response.text();

            throw new Error(
                errorText || `Unable to remove attachment: ${response.status}`
            );
        }

        // Remove the image ID so it cannot be sent in the next chat request.
        pendingImageAttachments =
            pendingImageAttachments.filter(
                item => item.attachmentId !== attachment.attachmentId
            );

        // Remove the attachment from local tracking.
        uploadedAttachments =
            uploadedAttachments.filter(
                item => item.attachmentId !== attachment.attachmentId
            );

        attachment.previewElement.remove();

        showUploadStatus(
            `${attachment.fileName} removed successfully.`
        );

        console.log(
            "Attachment removed:",
            attachment.attachmentId
        );

    } catch (error) {

        console.error("Attachment deletion error:", error);

        showUploadStatus(
            `Unable to remove ${attachment.fileName}: ${error.message}`,
            true
        );

        // Keep the preview so the user can retry deletion.
        removeButton.disabled = false;
        removeButton.textContent = "×";
    }
}

// ==========================================
// 10. CLEAR PENDING IMAGE ATTACHMENTS
// ==========================================

function clearPendingImageAttachments() {

    pendingImageAttachments = [];
    uploadedAttachments = [];

    if (attachmentPreview) {
        attachmentPreview.innerHTML = "";
    }

    showUploadStatus("");
}

// ==========================================
// 11. SEND MESSAGE TO SPRING BOOT
// ==========================================

async function sendMessage() {

    const message = messageInput.value.trim();

    const imageAttachmentIds =
        pendingImageAttachments.map(item => item.attachmentId);

    if (!message && imageAttachmentIds.length === 0) {
        return;
    }

    if (uploadInProgress) {
        showUploadStatus("Please wait until file upload finishes.", true);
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

    const messageToSend =
        message || "Please analyze the attached image.";

    addMessage(messageToSend, "user");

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
                    message: messageToSend,
                    sessionId: currentSessionId,
                    conversationId: currentConversationId,
                    attachmentIds: imageAttachmentIds
                })
            }
        );

        if (!response.ok) {
            throw new Error(`Backend error: ${response.status}`);
        }

        const data = await response.json();

        currentSessionId = data.sessionId || currentSessionId;

        currentConversationId =
            data.conversationId || currentConversationId;

        hideLoadingMessage();

        addMessage(
            data.response || "No response received.",
            "ai"
        );

        clearPendingImageAttachments();

        if (data.confirmationRequired) {

            confirmationPending = true;

            showConfirmationButtons();
        }

        await loadChatHistory();

    } catch (error) {

        hideLoadingMessage();

        console.error("Chat API error:", error);

        addMessage(
            "Unable to connect to the backend. Please check whether Spring Boot is running.",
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
// 12. SQL CONFIRMATION BUTTONS
// ==========================================

function showConfirmationButtons() {

    if (document.querySelector(".sql-action-container")) {
        return;
    }

    const actionContainer = document.createElement("div");

    actionContainer.classList.add(
        "chat-message",
        "ai-message",
        "sql-action-container"
    );

    const confirmButton = document.createElement("button");

    confirmButton.type = "button";
    confirmButton.textContent = "Confirm SQL";

    const cancelButton = document.createElement("button");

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

    chatMessages.scrollTop = chatMessages.scrollHeight;
}

// ==========================================
// 13. CONFIRM OR CANCEL SQL API
// ==========================================

async function handleSqlAction(endpoint, actionContainer) {

    if (sqlActionInProgress) {
        return;
    }

    sqlActionInProgress = true;

    const isConfirmation = endpoint === "/api/sql/confirm";

    const confirmButton =
        actionContainer.querySelector("button:first-child");

    const cancelButton =
        actionContainer.querySelector("button:last-child");

    try {

        if (!currentSessionId) {
            throw new Error(
                "Current ADK session ID is missing. Start a new conversation."
            );
        }

        const response = await fetch(
            `${API_BASE_URL}${endpoint}`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    sessionId: currentSessionId
                })
            }
        );

        if (!response.ok) {
            throw new Error(`SQL API error: ${response.status}`);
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

        console.error("SQL confirmation error:", error);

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
// 14. SEND BUTTON AND ENTER KEY
// ==========================================

sendButton.addEventListener("click", sendMessage);

messageInput.addEventListener("keydown", (event) => {

    if (event.key === "Enter" && !event.shiftKey) {

        event.preventDefault();

        sendMessage();
    }
});

// ==========================================
// 15. VIEW SWITCHING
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
// 16. CHAT HISTORY
// ==========================================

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

        console.error("Chat history loading error:", error);

        chatHistoryList.innerHTML = "";

        const errorMessage = document.createElement("p");

        errorMessage.className = "database-placeholder";
        errorMessage.textContent =
            "Unable to load chat history. Please try again.";

        chatHistoryList.appendChild(errorMessage);
    }
}

function renderChatHistory(history) {

    if (!chatHistoryList) {
        return;
    }

    chatHistoryList.innerHTML = "";

    if (!history.length) {

        const empty = document.createElement("p");

        empty.className = "database-placeholder";
        empty.textContent = "No conversations yet.";

        chatHistoryList.appendChild(empty);

        return;
    }

    history.forEach(conversation => {

        const button = document.createElement("button");

        button.type = "button";
        button.className = "history-item";

        button.textContent = conversation.title || "Conversation";
        button.title = conversation.title || "Conversation";

        if (
            currentConversationId &&
            conversation.id === currentConversationId
        ) {
            button.classList.add("active");
        }

        button.addEventListener("click", () => {
            openSavedConversation(conversation.id);
        });

        chatHistoryList.appendChild(button);
    });
}

// ==========================================
// 17. OPEN SAVED CONVERSATION
// ==========================================

async function openSavedConversation(conversationId) {

    if (!conversationId) {
        return;
    }

    if (
        chatRequestInProgress ||
        sqlActionInProgress ||
        uploadInProgress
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
            throw new Error("Unable to retrieve conversation details.");
        }

        const history = await historyResponse.json();

        const selectedConversation = history.find(
            item => item.id === conversationId
        );

        if (!selectedConversation) {
            throw new Error("Conversation not found in recent history.");
        }

        showChatView();

        chatArea.classList.add("chat-started");

        chatMessages.innerHTML = "";

        welcomeSection.style.display = "none";

        currentConversationId = selectedConversation.id;
        currentSessionId = selectedConversation.adkSessionId;

        currentHistoryId = selectedConversation.id;

        conversationStartedAt =
            selectedConversation.updatedAt || null;

        confirmationPending = false;

        clearPendingImageAttachments();

        currentConversation = [];

        messages.forEach(message => {

            const sender =
                message.role === "USER" ? "user" : "ai";

            const content = message.content || "";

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

        console.error("Conversation loading error:", error);

        addMessage(
            "Unable to load this conversation. Please try again.",
            "ai"
        );
    }
}

// ==========================================
// 18. SIDEBAR SECTION MANAGEMENT
// ==========================================

function closeSidebarSections() {

    if (chatHistoryContainer) {
        chatHistoryContainer.hidden = true;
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

    const submenu = document.getElementById("settingsSubmenu");

    if (submenu) {
        submenu.classList.remove("settings-submenu-open");
    }

    if (settingsButton) {
        settingsButton.setAttribute("aria-expanded", "false");
    }
}

// ==========================================
// 19. CHAT HISTORY SIDEBAR BUTTON
// ==========================================

if (chatHistoryButton && chatHistoryContainer) {

    chatHistoryButton.addEventListener("click", () => {

        const open = chatHistoryContainer.hidden;

        closeSidebarSections();

        chatHistoryContainer.hidden = !open;

        chatHistoryButton.classList.toggle("active", open);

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
// 20. INITIAL CHAT HISTORY LOAD
// ==========================================

loadChatHistory();

// ==========================================
// 21. NEW CHAT FUNCTIONALITY
// ==========================================

newChatButton.addEventListener("click", () => {

    if (chatRequestInProgress || sqlActionInProgress || uploadInProgress) {
        return;
    }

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

    clearPendingImageAttachments();

    loadChatHistory();
});

// ==========================================
// 22. SIDEBAR MENU
// ==========================================

menuButton.addEventListener("click", () => {

    sidebar.classList.toggle("sidebar-hidden");

});

// ==========================================
// 23. LOAD DATABASES
// ==========================================

databasesButton.addEventListener("click", async () => {

    const wasOpen =
        window.getComputedStyle(databaseListContainer).display !== "none";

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

    const loadingMessage = document.createElement("p");

    loadingMessage.classList.add("database-placeholder");
    loadingMessage.textContent = "Loading databases...";

    databaseList.appendChild(loadingMessage);

    databasesButton.disabled = true;

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/databases`
        );

        if (!response.ok) {
            throw new Error(`API error: ${response.status}`);
        }

        const databases = await response.json();

        console.log("Available databases:", databases);

        databaseList.innerHTML = "";

        if (!Array.isArray(databases) || databases.length === 0) {

            databaseList.dataset.loaded = "true";

            const emptyMessage = document.createElement("p");

            emptyMessage.classList.add("database-placeholder");
            emptyMessage.textContent = "No databases found.";

            databaseList.appendChild(emptyMessage);

            return;
        }

        databaseList.dataset.loaded = "true";

        databases.forEach((database) => {

            const databaseName =
                typeof database === "string"
                    ? database
                    : database.datname ||
                    database.database_name ||
                    database.name ||
                    database.databaseName;

            if (!databaseName) {
                return;
            }

            const databaseItem = document.createElement("button");

            databaseItem.classList.add("database-item");
            databaseItem.type = "button";

            const icon = document.createElement("span");

            icon.classList.add("database-item-icon");
            icon.textContent = "🗄️";

            const name = document.createElement("span");

            name.classList.add("database-item-name");
            name.textContent = databaseName;

            databaseItem.appendChild(icon);
            databaseItem.appendChild(name);

            databaseItem.addEventListener("click", async () => {

                document.querySelectorAll(".database-item")
                    .forEach(item => {
                        item.classList.remove("active");
                    });

                databaseItem.classList.add("active");

                await openDatabase(databaseName);
            });

            databaseList.appendChild(databaseItem);
        });

    } catch (error) {

        console.error("Database loading error:", error);

        databaseList.dataset.loaded = "false";

        databaseList.innerHTML = "";

        const errorMessage = document.createElement("p");

        errorMessage.classList.add("database-placeholder");
        errorMessage.textContent =
            "Unable to load databases. Please try again.";

        databaseList.appendChild(errorMessage);

    } finally {

        databasesButton.disabled = false;
    }
});

// ==========================================
// 24. OPEN SELECTED DATABASE
// ==========================================

async function openDatabase(databaseName) {

    selectedDatabase = databaseName;

    selectedTable = null;

    currentPage = 0;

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
                    .forEach(item => {
                        item.classList.remove("active");
                    });

                tableButton.classList.add("active");

                await openTable(tableName, 0);
            });

            tableList.appendChild(tableButton);
        });

    } catch (error) {

        console.error("Table loading error:", error);

        showTableListMessage(
            "Unable to load tables. Check the backend API."
        );
    }
}

// ==========================================
// 25. SHOW TABLE LIST MESSAGE
// ==========================================

function showTableListMessage(message) {

    tableList.innerHTML = "";

    const messageElement = document.createElement("p");

    messageElement.classList.add("browser-empty-state");
    messageElement.textContent = message;

    tableList.appendChild(messageElement);
}

// ==========================================
// 26. OPEN TABLE AND LOAD RECORDS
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
// 27. RENDER TABLE DATA
// ==========================================

function renderTableData(tableData) {

    const columns = tableData.columns || [];
    const rows = tableData.rows || [];

    totalRows = Number(tableData.totalRows || 0);
    totalPages = Math.ceil(totalRows / pageSize);

    const actualPage = Number(
        tableData.page !== undefined
            ? tableData.page
            : currentPage
    );

    currentPage = actualPage;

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
// 28. PAGINATION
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
// 29. REFRESH SELECTED TABLE
// ==========================================

refreshTableButton.addEventListener("click", async () => {

    if (selectedTable) {

        await openTable(selectedTable, currentPage);

    } else if (selectedDatabase) {

        await openDatabase(selectedDatabase);
    }
});

// ==========================================
// 30. BACK TO CHAT
// ==========================================

backToChatButton.addEventListener("click", () => {

    showChatView();

});

// ==========================================
// 31. SETTINGS MENU
// ==========================================

const settingsSubmenu =
    document.getElementById("settingsSubmenu");

settingsButton.addEventListener("click", () => {

    if (!settingsSubmenu) {
        return;
    }

    const shouldOpen =
        !settingsSubmenu.classList.contains("settings-submenu-open");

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

// ==========================================
// 32. DATABASE CONNECTION STATUS
// ==========================================

function updateDatabaseConnectionStatus(connected) {

    const statusElement =
        document.getElementById("databaseConnectionStatus");

    const dotElement =
        document.getElementById("databaseConnectionDot");

    if (!statusElement || !dotElement) {
        return;
    }

    statusElement.textContent =
        connected ? "● Connected" : "● Disconnected";

    statusElement.classList.toggle("connected-status", connected);
    statusElement.classList.toggle("disconnected-status", !connected);

    dotElement.classList.toggle("connected-dot", connected);
    dotElement.classList.toggle("disconnected-dot", !connected);

    dotElement.setAttribute(
        "aria-label",
        connected ? "Database connected" : "Database disconnected"
    );
}

function getConnectionState(databaseInfo) {

    if (typeof databaseInfo === "boolean") {
        return databaseInfo;
    }

    if (typeof databaseInfo === "string") {

        const value = databaseInfo.trim().toLowerCase();

        if (/disconnected|not connected|failed|error|down|offline/.test(value)) {
            return false;
        }

        if (/connected|success|online|active|\bup\b/.test(value)) {
            return true;
        }

        return false;
    }

    if (!databaseInfo || typeof databaseInfo !== "object") {
        return false;
    }

    const booleanFields = [
        "connected",
        "isConnected",
        "connectionSuccessful",
        "success"
    ];

    for (const field of booleanFields) {

        if (typeof databaseInfo[field] === "boolean") {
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

        if (/disconnected|not connected|failed|error|down|offline/.test(value)) {
            return false;
        }

        if (/connected|success|online|active|\bup\b/.test(value)) {
            return true;
        }
    }

    return true;
}

async function checkDatabaseConnection() {

    updateDatabaseConnectionStatus(false);

    try {

        const response = await fetch(
            `${API_BASE_URL}/api/database/connection`,
            { cache: "no-store" }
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
                // A plain-text response is also supported.
            }
        }

        console.log(
            "Database connection response:",
            databaseInfo
        );

        const connected = getConnectionState(databaseInfo);

        updateDatabaseConnectionStatus(connected);

        return databaseInfo;

    } catch (error) {

        console.error("Database connection error:", error);

        updateDatabaseConnectionStatus(false);

        return null;
    }
}

// ==========================================
// 33. INITIALIZE APPLICATION
// ==========================================

checkDatabaseConnection();
