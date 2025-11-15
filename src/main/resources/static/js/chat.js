let stompClient = null;
let currentUsername = null;
let connected = false;

// Initialize chat when page loads
document.addEventListener('DOMContentLoaded', function() {
    initializeChat();
});

function initializeChat() {
    // Get current user from session (we'll set this after login)
    fetchCurrentUser();
    
    // Connect to WebSocket
    connect();
    
    // Setup event listeners
    document.getElementById('send-btn').addEventListener('click', sendMessage);
    document.getElementById('message-input').addEventListener('keypress', function(e) {
        if (e.key === 'Enter') {
            sendMessage();
        }
    });
    
    document.getElementById('image-input').addEventListener('change', handleImageUpload);
    document.getElementById('logout-btn').addEventListener('click', logout);
}

function fetchCurrentUser() {
    fetch('/api/current-user')
        .then(response => {
            if (response.ok) {
                return response.json();
            }
            throw new Error('Not authenticated');
        })
        .then(data => {
            if (data.authenticated && data.username) {
                currentUsername = data.username;
                const currentUserEl = document.getElementById('current-user');
                if (currentUserEl) {
                    currentUserEl.textContent = data.username;
                }
            }
        })
        .catch(err => {
            console.error('Error fetching current user:', err);
            // Redirect to login if not authenticated
            window.location.href = '/login';
        });
}

function connect() {
    const socket = new SockJS('/ws');
    stompClient = Stomp.over(socket);
    
    stompClient.connect({}, function(frame) {
        connected = true;
        console.log('Connected: ' + frame);
        
        // Subscribe to public messages
        stompClient.subscribe('/topic/public', function(message) {
            const chatMessage = JSON.parse(message.body);
            displayMessage(chatMessage);
        });
        
        // Subscribe to user updates
        stompClient.subscribe('/topic/users', function(message) {
            const users = JSON.parse(message.body);
            updateUsersList(users);
        });
        
        // Subscribe to message seen updates
        stompClient.subscribe('/topic/messageSeen', function(message) {
            const chatMessage = JSON.parse(message.body);
            updateMessageSeenStatus(chatMessage);
        });
        
        // Load existing messages
        loadMessages();
        
        // Load online users
        loadOnlineUsers();
        
        // Notify server that user joined
        const joinMessage = {
            type: 'JOIN',
            sender: getCurrentUsername(),
            content: getCurrentUsername() + ' joined'
        };
        stompClient.send('/app/chat.addUser', {}, JSON.stringify(joinMessage));
    }, function(error) {
        console.error('Connection error:', error);
        connected = false;
        setTimeout(connect, 5000); // Retry connection
    });
}

function getCurrentUsername() {
    if (!currentUsername) {
        const userElement = document.getElementById('current-user');
        if (userElement && userElement.textContent) {
            currentUsername = userElement.textContent.trim();
        } else {
            // Fetch from API if not set
            fetchCurrentUser();
            // Return a temporary value while fetching
            return 'Loading...';
        }
    }
    return currentUsername;
}

function loadMessages() {
    fetch('/api/messages')
        .then(response => response.json())
        .then(messages => {
            const container = document.getElementById('messages-container');
            container.innerHTML = '';
            messages.forEach(message => {
                displayMessage(message);
            });
            scrollToBottom();
        })
        .catch(err => console.error('Error loading messages:', err));
}

function loadOnlineUsers() {
    fetch('/api/users/online')
        .then(response => response.json())
        .then(users => {
            updateUsersList(users);
        })
        .catch(err => console.error('Error loading users:', err));
}

function sendMessage() {
    const input = document.getElementById('message-input');
    const content = input.value.trim();
    
    if (content && connected) {
        const message = {
            sender: getCurrentUsername(),
            content: content,
            type: 'TEXT',
            timestamp: new Date().toISOString()
        };
        
        stompClient.send('/app/chat.sendMessage', {}, JSON.stringify(message));
        input.value = '';
    }
}

function handleImageUpload(event) {
    const file = event.target.files[0];
    if (file && file.type.startsWith('image/')) {
        const reader = new FileReader();
        reader.onload = function(e) {
            const imageData = e.target.result;
            
            if (connected) {
                const message = {
                    sender: getCurrentUsername(),
                    content: imageData,
                    type: 'IMAGE',
                    timestamp: new Date().toISOString()
                };
                
                stompClient.send('/app/chat.sendMessage', {}, JSON.stringify(message));
            }
        };
        reader.readAsDataURL(file);
        
        // Reset input
        event.target.value = '';
    }
}

function displayMessage(message) {
    const container = document.getElementById('messages-container');
    const messageDiv = document.createElement('div');
    messageDiv.className = 'message';
    messageDiv.id = 'msg-' + message.id;
    
    if (message.sender === getCurrentUsername()) {
        messageDiv.classList.add('own');
    }
    
    const isJoinMessage = message.type === 'JOIN';
    if (isJoinMessage) {
        messageDiv.className = 'join-message';
        messageDiv.textContent = message.content;
    } else {
        const header = document.createElement('div');
        header.className = 'message-header';
        
        const sender = document.createElement('span');
        sender.className = 'message-sender';
        sender.textContent = message.sender;
        
        const time = document.createElement('span');
        time.className = 'message-time';
        time.textContent = formatTime(message.timestamp);
        
        header.appendChild(sender);
        header.appendChild(time);
        
        const contentDiv = document.createElement('div');
        contentDiv.className = 'message-content';
        
        if (message.type === 'IMAGE') {
            const img = document.createElement('img');
            img.src = message.content;
            img.className = 'message-image';
            img.alt = 'Shared image';
            contentDiv.appendChild(img);
        } else {
            contentDiv.textContent = message.content;
        }
        
        const statusDiv = document.createElement('div');
        statusDiv.className = 'message-status';
        statusDiv.id = 'status-' + message.id;
        updateMessageStatus(statusDiv, message);
        
        messageDiv.appendChild(header);
        messageDiv.appendChild(contentDiv);
        messageDiv.appendChild(statusDiv);
        
        // Mark message as seen
        if (message.sender !== getCurrentUsername()) {
            markMessageAsSeen(message.id);
        }
    }
    
    container.appendChild(messageDiv);
    scrollToBottom();
}

function updateMessageStatus(statusDiv, message) {
    if (message.sender === getCurrentUsername()) {
        const seenCount = message.seenBy ? message.seenBy.length : 0;
        if (seenCount > 0) {
            statusDiv.textContent = `Seen by ${seenCount} user(s)`;
            statusDiv.classList.add('seen');
        } else {
            statusDiv.textContent = 'Sent';
        }
    }
}

function updateMessageSeenStatus(message) {
    const statusDiv = document.getElementById('status-' + message.id);
    if (statusDiv) {
        updateMessageStatus(statusDiv, message);
    }
}

function markMessageAsSeen(messageId) {
    if (connected && messageId) {
        stompClient.send('/app/chat.markSeen', {}, JSON.stringify({
            messageId: messageId
        }));
    }
}

function updateUsersList(users) {
    const container = document.getElementById('users-list');
    container.innerHTML = '';
    
    if (users.length === 0) {
        container.innerHTML = '<div class="loading">No users online</div>';
        return;
    }
    
    users.forEach(user => {
        const userDiv = document.createElement('div');
        userDiv.className = 'user-item';
        
        const status = document.createElement('div');
        status.className = 'user-status';
        if (!user.online) {
            status.classList.add('offline');
        }
        
        const name = document.createElement('span');
        name.className = 'user-name';
        name.textContent = user.username;
        
        // Set current user if not set
        if (!currentUsername && user.online) {
            const currentUserEl = document.getElementById('current-user');
            if (currentUserEl && !currentUserEl.textContent) {
                currentUsername = user.username;
                currentUserEl.textContent = user.username;
            }
        }
        
        userDiv.appendChild(status);
        userDiv.appendChild(name);
        container.appendChild(userDiv);
    });
}

function formatTime(timestamp) {
    if (!timestamp) return '';
    const date = new Date(timestamp);
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function scrollToBottom() {
    const container = document.getElementById('messages-container');
    container.scrollTop = container.scrollHeight;
}

function logout() {
    if (stompClient && connected) {
        stompClient.disconnect();
    }
    
    fetch('/api/logout', {
        method: 'POST',
        credentials: 'include'
    })
    .then(() => {
        window.location.href = '/login?logout=true';
    })
    .catch(err => {
        console.error('Logout error:', err);
        window.location.href = '/login';
    });
}

// Handle page unload
window.addEventListener('beforeunload', function() {
    if (stompClient && connected) {
        stompClient.disconnect();
    }
});

