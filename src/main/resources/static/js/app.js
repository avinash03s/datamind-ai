// ==========================================
// GET HTML ELEMENTS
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


// ==========================================
// LIGHT AND DARK THEME
// ==========================================

const savedTheme = localStorage.getItem("datamind-theme");

if (savedTheme === "dark") {

    document.body.classList.add("dark-theme");
    themeButton.textContent = "☾";

} else {

    themeButton.textContent = "☼";

}

themeButton.addEventListener("click", function () {

    document.body.classList.toggle("dark-theme");

    const isDark = document.body.classList.contains("dark-theme");

    if (isDark) {

        themeButton.textContent = "☾";

        localStorage.setItem("datamind-theme", "dark");

    } else {

        themeButton.textContent = "☼";

        localStorage.setItem("datamind-theme", "light");

    }

});


// ==========================================
// CHAT INPUT PLACEHOLDER
// ==========================================

messageInput.placeholder = "Manage your database using AI...";


// ==========================================
// SEND MESSAGE
// ==========================================

function sendMessage() {

    const message = messageInput.value.trim();

    if (message === "") {
        return;
    }

    // Hide welcome section
    welcomeSection.style.display = "none";

    // Create user message
    const userMessage = document.createElement("div");

    userMessage.className = "chat-message user-message";

    userMessage.textContent = message;

    chatMessages.appendChild(userMessage);

    // Clear input
    messageInput.value = "";

    // Scroll to latest message
    chatMessages.scrollTop = chatMessages.scrollHeight;

}


// ==========================================
// SEND BUTTON EVENT
// ==========================================

sendButton.addEventListener("click", sendMessage);


// ==========================================
// ENTER TO SEND
// SHIFT + ENTER FOR NEW LINE
// ==========================================

messageInput.addEventListener("keydown", function (event) {

    if (event.key === "Enter" && !event.shiftKey) {

        event.preventDefault();

        sendMessage();

    }

});


// ==========================================
// NEW CHAT
// ==========================================

newChatButton.addEventListener("click", function () {

    chatMessages.innerHTML = "";

    messageInput.value = "";

    welcomeSection.style.display = "flex";

});


// ==========================================
// SIDEBAR TOGGLE
// ==========================================

menuButton.addEventListener("click", function () {

    sidebar.classList.toggle("sidebar-hidden");

});


// ==========================================
// DATABASES BUTTON
// ==========================================

databasesButton.addEventListener("click", function () {

    alert("Database management integration is pending.");

});


// ==========================================
// SETTINGS BUTTON
// ==========================================

settingsButton.addEventListener("click", function () {

    alert("Settings page integration is pending.");

});