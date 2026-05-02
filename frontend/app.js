// ==========================================
// ShieldLife UI JavaScript (LocalStorage Mock Database)
// ==========================================

// --- MOCK DATABASE INIT (Only runs once) ---
if (!localStorage.getItem('db_initialized')) {
    const defaultData = {
        policies: [
            { id: 'H1', name: 'Health Secure Plus', type: 'Health', premium: 12000, cover: 500000 },
            { id: 'V1', name: 'Car Shield Elite', type: 'Vehicle', premium: 8000, cover: 300000 },
            { id: 'L1', name: 'Life Protect Pro', type: 'Life', premium: 15000, cover: 1000000 }
        ],
        enrollments: [
            { eId: 'E1', userId: 'user', pid: 'H1', pname: 'Health Secure Plus', type: 'Health', premium: 12000, date: '2026-01-15' }
        ],
        claims: [
            { id: 'CLM-001', userId: 'user', pid: 'H1', amount: 5000, date: '2026-04-12', status: 'Pending' }
        ],
        users: {
            'user': { id: 'user', name: 'Sanjay', walletBalance: 50000 },
            'admin': { id: 'admin', name: 'Super Admin', walletBalance: 0 }
        }
    };
    localStorage.setItem('mock_db_policies', JSON.stringify(defaultData.policies));
    localStorage.setItem('mock_db_enrollments', JSON.stringify(defaultData.enrollments));
    localStorage.setItem('mock_db_claims', JSON.stringify(defaultData.claims));
    localStorage.setItem('mock_db_users', JSON.stringify(defaultData.users));
    localStorage.setItem('db_initialized', 'true');
}

// Data Utility Functions
const getDB = (key) => JSON.parse(localStorage.getItem(key) || '[]');
const setDB = (key, val) => localStorage.setItem(key, JSON.stringify(val));
const getUsers = () => JSON.parse(localStorage.getItem('mock_db_users') || '{}');
const setUsers = (val) => localStorage.setItem('mock_db_users', JSON.stringify(val));

// --- Global User State ---
const currentUser = JSON.parse(localStorage.getItem('currentUser') || 'null');

// --- Auth Page Logic ---
const authTabs = document.querySelectorAll('.auth-tab');
const authForms = document.querySelectorAll('.auth-form');

if (authTabs.length > 0) {
    authTabs.forEach(tab => {
        tab.addEventListener('click', () => {
            authTabs.forEach(t => t.classList.remove('active'));
            authForms.forEach(f => f.classList.remove('active'));
            tab.classList.add('active');
            const targetId = tab.getAttribute('data-target');
            document.getElementById(targetId).classList.add('active');
        });
    });
}

function handleLogin(e, role) {
    e.preventDefault();
    const form = e.target;
    const username = form.querySelector('input[type="text"]').value.trim();
    const password = form.querySelector('input[type="password"]').value.trim();

    const users = getUsers();

    if (role === 'admin') {
        if (username !== 'admin' || password !== 'admin') {
            alert("Invalid admin credentials.");
            return;
        }
        const loggedUser = users['admin'] || { id: 'admin', name: 'Super Admin', walletBalance: 0 };
        loggedUser._role = 'admin';
        localStorage.setItem('currentUser', JSON.stringify(loggedUser));
        window.location.href = 'admin-dashboard.html';
    } else {
        const foundUser = users[username];
        if (!foundUser) {
            alert("Username not found. Please register first.");
            return;
        }
        if (foundUser.password && foundUser.password !== password) {
            alert("Incorrect password. Please try again.");
            return;
        }
        foundUser._role = 'user';
        localStorage.setItem('currentUser', JSON.stringify(foundUser));
        window.location.href = 'user-dashboard.html';
    }
}

function handleRegister(e) {
    e.preventDefault();

    const name     = document.getElementById('reg-name').value.trim();
    const age      = document.getElementById('reg-age').value.trim();
    const gender   = document.getElementById('reg-gender').value;
    const phone    = document.getElementById('reg-phone').value.trim();
    const username = document.getElementById('reg-username').value.trim();
    const password = document.getElementById('reg-password').value.trim();

    if (!name || !age || !gender || !phone || !username || !password) {
        alert("Please fill in all fields.");
        return;
    }

    const users = getUsers();

    if (users[username]) {
        alert("Username already exists. Please choose a different one.");
        return;
    }

    // Save new user to mock DB
    users[username] = {
        id: username,
        name: name,
        age: parseInt(age),
        gender: gender,
        phone: phone,
        password: password,
        walletBalance: 0
    };
    setUsers(users);

    alert("Account created successfully! You can now log in.");

    // Switch to login tab automatically
    document.querySelectorAll('.auth-tab').forEach(t => t.classList.remove('active'));
    document.querySelectorAll('.auth-form').forEach(f => f.classList.remove('active'));
    document.querySelector('[data-target="user-login"]').classList.add('active');
    document.getElementById('user-login').classList.add('active');
}

function logout() {
    localStorage.removeItem('currentUser');
    window.location.href = 'index.html';
}

// --- Dashboard General Logic ---
function switchSection(sectionId, element) {
    document.querySelectorAll('.content-section').forEach(sec => sec.classList.remove('active'));
    document.querySelectorAll('.sidebar-item').forEach(item => item.classList.remove('active'));
    document.getElementById(sectionId).classList.add('active');
    element.classList.add('active');
}

// --- Dashboard Population (Runs on Page Load) ---
document.addEventListener('DOMContentLoaded', () => {
    
    // Redirect if not logged in
    const isDashboard = window.location.pathname.includes('dashboard');
    if (isDashboard && !currentUser) {
        window.location.href = 'auth.html';
        return;
    }
    
    // Update generic UI names/wallet
    const currentDBUser = currentUser ? getUsers()[currentUser.id] : null;
    if (currentDBUser) {
        const nameEl = document.getElementById('user-name');
        if (nameEl) nameEl.innerText = "Hello, " + currentDBUser.name;
        
        const walletEl = document.getElementById('display-wallet');
        if (walletEl && currentUser._role !== 'admin') walletEl.innerText = "Wallet: ₹" + (currentDBUser.walletBalance || 0).toFixed(2);
        
        const bigWalletEl = document.getElementById('wallet-balance-big');
        if (bigWalletEl && currentUser._role !== 'admin') bigWalletEl.innerText = "₹" + (currentDBUser.walletBalance || 0).toFixed(2);
    }

    // 1. Setup Catalogs
    const userCatBody = document.getElementById('catalog-body');
    const adminCatBody = document.getElementById('admin-catalog-body');
    const policies = getDB('mock_db_policies');
    
    if (userCatBody || adminCatBody) {
        let rows = policies.map(p => `
            <tr>
                <td>${p.id}</td>
                <td><strong>${p.name}</strong></td>
                <td><span style="background: var(--border); padding: 0.2rem 0.5rem; border-radius: 4px; font-size: 0.8rem;">${p.type}</span></td>
                <td>₹${p.premium}</td>
                <td>₹${p.cover}</td>
                ${userCatBody ? `<td><button class="btn btn-secondary text-sm" onclick="enroll('${p.id}')">Enroll</button></td>` : ''}
            </tr>
        `).join('');
        
        if(userCatBody) userCatBody.innerHTML = rows;
        if(adminCatBody) adminCatBody.innerHTML = rows;
    }

    // 2. Setup User Enrollments
    const myEnrollmentsBody = document.getElementById('enrollments-body');
    if (myEnrollmentsBody && currentUser) {
        const enrollments = getDB('mock_db_enrollments').filter(e => e.userId === currentUser.id);
        myEnrollmentsBody.innerHTML = enrollments.map(e => `
            <tr>
                <td>${e.pid}</td>
                <td><strong>${e.pname}</strong></td>
                <td>${e.type}</td>
                <td>₹${e.premium}</td>
                <td>${e.date}</td>
            </tr>
        `).join('');
    }

    // 3. Setup User Claims
    const myClaimsBody = document.getElementById('claims-body');
    if (myClaimsBody && currentUser) {
        const claimList = getDB('mock_db_claims').filter(c => c.userId === currentUser.id);
        myClaimsBody.innerHTML = claimList.map(c => `
            <tr>
                <td>${c.id}</td>
                <td>${c.pid}</td>
                <td>₹${c.amount}</td>
                <td>${c.date}</td>
                <td><strong>${formatStatus(c.status)}</strong></td>
            </tr>
        `).join('');
    }

    // 4. Setup Admin Claims
    const adminClaimsBody = document.getElementById('admin-claims-body');
    if (adminClaimsBody) {
        const claimList = getDB('mock_db_claims');
        adminClaimsBody.innerHTML = claimList.map(c => `
            <tr>
                <td>${c.id}</td>
                <td>${c.userId}</td>
                <td>${c.pid}</td>
                <td>₹${c.amount}</td>
                <td>${c.date}</td>
                <td><strong>${formatStatus(c.status)}</strong></td>
                <td>
                    <button class="btn btn-primary" style="background:var(--success)" onclick="updateClaimStatus('${c.id}', 'Approved')"><i class="fa-solid fa-check"></i></button>
                    <button class="btn btn-primary" style="background:var(--danger)" onclick="updateClaimStatus('${c.id}', 'Rejected')"><i class="fa-solid fa-xmark"></i></button>
                </td>
            </tr>
        `).join('');
    }

});

function formatStatus(status) {
    if(status === 'Approved') return '<span style="color:var(--success)">Approved</span>';
    if(status === 'Rejected') return '<span style="color:var(--danger)">Rejected</span>';
    return '<span style="color:var(--warning)">Pending</span>';
}

// --- Action Triggers (Saves to DB) ---

function enroll(policyId) {
    const policies = getDB('mock_db_policies');
    const pol = policies.find(p => p.id === policyId);
    if (!pol) return alert("Invalid policy!");

    const enrollments = getDB('mock_db_enrollments');
    enrollments.push({
        eId: 'E' + Math.floor(Math.random()*1000),
        userId: currentUser.id,
        pid: pol.id,
        pname: pol.name,
        type: pol.type,
        premium: pol.premium,
        date: new Date().toISOString().split('T')[0]
    });
    setDB('mock_db_enrollments', enrollments);
    alert(`Successfully enrolled in ${pol.name}!`);
    window.location.reload();
}

function showFileClaimModal() {
    let pid = prompt("Enter Policy ID to claim against (e.g. H1):");
    if(!pid) return;
    let amt = prompt("Enter Claim Amount (INR):");
    if(!amt) return;
    
    const claims = getDB('mock_db_claims');
    claims.push({
        id: 'CLM-' + Math.floor(Math.random()*1000),
        userId: currentUser.id,
        pid: pid,
        amount: parseFloat(amt),
        date: new Date().toISOString().split('T')[0],
        status: 'Pending'
    });
    setDB('mock_db_claims', claims);
    
    alert("Claim submitted securely to the database.");
    window.location.reload();
}

function updateClaimStatus(claimId, newStatus) {
    const claims = getDB('mock_db_claims');
    const claim = claims.find(c => c.id === claimId);
    if (claim) {
        claim.status = newStatus;
        setDB('mock_db_claims', claims);
        alert('Claim marked as ' + newStatus);
        window.location.reload();
    }
}

function addFunds() {
    let amt = document.getElementById('topup-amount').value;
    if(!amt) return alert("Enter an amount!");

    const users = getUsers();
    const u = users[currentUser.id];
    u.walletBalance += parseFloat(amt);
    setUsers(users);

    alert("Wallet topped up instantly. Database updated.");
    window.location.reload();
}
