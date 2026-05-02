// ==========================================
// ShieldLife UI JavaScript (Spring Boot REST API)
// ==========================================

function showNotification(message, type = 'success') {
    let container = document.getElementById('notification-container');
    if (!container) {
        container = document.createElement('div');
        container.id = 'notification-container';
        container.className = 'notification-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `notification ${type}`;
    const icon = type === 'success' ? 'fa-check-circle' : (type === 'error' ? 'fa-circle-xmark' : 'fa-triangle-exclamation');
    toast.innerHTML = `
        <i class="fa-solid ${icon}"></i>
        <span>${message}</span>
    `;
    container.appendChild(toast);

    setTimeout(() => {
        toast.style.animation = 'fadeOut 0.3s ease forwards';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

// --- Global User State ---
let currentUser = JSON.parse(localStorage.getItem('currentUser') || 'null');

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

async function handleLogin(e, role) {
    e.preventDefault();
    const form = e.target;
    const username = form.querySelector('input[type="text"]').value;
    const password = form.querySelector('input[type="password"]').value;
    
    try {
        const response = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password, role })
        });
        
        const data = await response.json();
        if (data.success) {
            currentUser = data.user;
            currentUser._role = data.role;
            localStorage.setItem('currentUser', JSON.stringify(currentUser));
            window.location.href = data.role === 'admin' ? 'admin-dashboard.html' : 'user-dashboard.html';
        } else {
            showNotification(data.message || 'Login failed', 'error');
        }
    } catch (err) {
        showNotification('Error connecting to server', 'error');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const name     = document.getElementById('reg-name').value.trim();
    const email    = document.getElementById('reg-email').value.trim();
    const age      = document.getElementById('reg-age').value.trim();
    const gender   = document.getElementById('reg-gender').value;
    const phone    = document.getElementById('reg-phone').value.trim();
    const username = document.getElementById('reg-username').value.trim();
    const password = document.getElementById('reg-password').value;

    if (!name || !email || !age || !phone || !username || !password) {
        showNotification('Please fill in all fields.', 'warning');
        return;
    }

    try {
        console.log('Attempting registration with payload:', { name, email, username, password, role: 'user', age, gender, phone });
        const response = await fetch('/api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, username, password, role: 'user', age, gender, phone })
        });

        console.log('Registration response status:', response.status);
        const data = await response.json();
        console.log('Registration response data:', data);

        if (data.success) {
            showNotification('Registration successful! You can now login.');
            // Switch to the User Login tab
            document.querySelectorAll('.auth-tab').forEach(t => t.classList.remove('active'));
            document.querySelectorAll('.auth-form').forEach(f => f.classList.remove('active'));
            document.querySelector('.auth-tab[data-target="user-login"]').classList.add('active');
            document.getElementById('user-login').classList.add('active');
        } else {
            showNotification(data.message || 'Registration failed', 'error');
        }
    } catch (err) {
        console.error('Registration error:', err);
        showNotification('Error connecting to server. Check console for details.', 'error');
    }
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
    if (element) element.classList.add('active');
    
    // Save state
    sessionStorage.setItem('activeTab', sectionId);
}

async function refreshDashboard() {
    if (!currentUser) return;
    
    // Refresh user wallet data from server
    if (currentUser._role !== 'admin') {
        try {
            const res = await fetch(`/api/users/${currentUser.id}`);
            if (res.ok) {
                const updatedUser = await res.json();
                updatedUser._role = currentUser._role;
                currentUser = updatedUser;
                localStorage.setItem('currentUser', JSON.stringify(currentUser));
                
                // Update UI elements
                const walletEl = document.getElementById('display-wallet');
                if (walletEl) walletEl.innerText = "Wallet: ₹" + (currentUser.walletBalance || 0).toFixed(2);
                
                const bigWalletEl = document.getElementById('wallet-balance-big');
                if (bigWalletEl) bigWalletEl.innerText = "₹" + (currentUser.walletBalance || 0).toFixed(2);
            }
        } catch (e) { console.error('Failed to refresh user data', e); }
    }

    await loadPolicies();
    if (currentUser._role === 'admin') {
        await loadAdminClaims();
        await loadAdminMetrics();
        if (currentUser.role === 'ALL') {
            await loadPendingPolicies();
        }
    } else {
        await loadUserEnrollments();
        await loadUserClaims();
        await loadUserBills();
    }
}

// --- Dashboard Population (Runs on Page Load) ---
document.addEventListener('DOMContentLoaded', async () => {
    
    // Redirect if not logged in
    const isDashboard = window.location.pathname.includes('dashboard');
    if (isDashboard && !currentUser) {
        window.location.href = 'auth.html';
        return;
    }
    
    // Refresh user data if user is logged in
    if (currentUser && currentUser._role !== 'admin') {
        try {
            const res = await fetch(`/api/users/${currentUser.id}`);
            if (res.ok) {
                const updatedUser = await res.json();
                updatedUser._role = currentUser._role;
                currentUser = updatedUser;
                localStorage.setItem('currentUser', JSON.stringify(currentUser));
            }
        } catch (e) { console.error('Failed to refresh user data', e); }
    }
    
    if (currentUser) {
        const nameEl = document.getElementById('display-name');
        if (nameEl) nameEl.innerText = currentUser.name;
        
        const adminNameEl = document.getElementById('admin-name');
        if (adminNameEl) adminNameEl.innerText = "Role: " + currentUser.name;
        
        const walletEl = document.getElementById('display-wallet');
        if (walletEl && currentUser._role !== 'admin') walletEl.innerText = "Wallet: ₹" + (currentUser.walletBalance || 0).toFixed(2);
        
        const bigWalletEl = document.getElementById('wallet-balance-big');
        if (bigWalletEl && currentUser._role !== 'admin') bigWalletEl.innerText = "₹" + (currentUser.walletBalance || 0).toFixed(2);
        
        // Populate profile form if it exists
        const profileName = document.getElementById('profile-name');
        if (profileName) profileName.value = currentUser.name || '';
        
        const profileEmail = document.getElementById('profile-email');
        if (profileEmail) profileEmail.value = currentUser.email || '';
        
        const profilePhone = document.getElementById('profile-phone');
        if (profilePhone) profilePhone.value = currentUser.phone || '';
        
        const profileAge = document.getElementById('profile-age');
        if (profileAge) profileAge.value = currentUser.age || '';
        
        const profileGender = document.getElementById('profile-gender');
        if (profileGender) profileGender.value = currentUser.gender || 'Male';
    }

    // Load Data
    if (isDashboard) {
        // Restore tab state ASAP to prevent flicker
        const savedTab = sessionStorage.getItem('activeTab');
        if (savedTab) {
            const tabBtn = document.querySelector(`.sidebar-item[data-target="${savedTab}"]`);
            if (tabBtn) switchSection(savedTab, tabBtn);
        }

        await refreshDashboard();

        // Restrict Add Policy dropdown based on manager role
        if (currentUser && currentUser._role === 'admin' && currentUser.role !== 'ALL') {
            const apType = document.getElementById('ap-type');
            if (apType) {
                Array.from(apType.options).forEach(opt => {
                    if (opt.value !== currentUser.role) {
                        opt.disabled = true;
                        opt.style.display = 'none';
                    } else {
                        opt.selected = true;
                    }
                });
                // Disable the dropdown so they can't change it at all
                apType.style.backgroundColor = 'var(--background)';
                apType.style.cursor = 'not-allowed';
            }
        }
    } else {
        // Also load policies for the public landing page if the element exists
        if (document.getElementById('public-catalog-grid') || document.getElementById('public-catalog-body')) {
            await loadPolicies();
        }
    }
});

async function loadPolicies() {
    const catalogGrid = document.getElementById('catalog-grid') || document.getElementById('public-catalog-grid');
    const adminCatBody = document.getElementById('admin-catalog-body');
    const publicCatBody = document.getElementById('public-catalog-body');
    
    if (!catalogGrid && !adminCatBody && !publicCatBody) return;
    
    try {
        let url = '/api/policies';
        if (currentUser && currentUser._role === 'admin') {
            url += `?role=${currentUser.role}`;
        }
        const res = await fetch(url);
        let policies = await res.json();
        window.loadedPolicies = policies; // Store globally for details modal
        
        // Filter based on URL params (for catalog.html links)
        const urlParams = new URLSearchParams(window.location.search);
        const categoryFilter = urlParams.get('category');
        const subFilter = urlParams.get('sub');
        
        if (categoryFilter) {
            policies = policies.filter(p => p.category.toLowerCase() === categoryFilter.toLowerCase());
            
            if (subFilter) {
                policies = policies.filter(p => p.policyName.toLowerCase().includes(subFilter.toLowerCase()) || 
                                                (subFilter === 'bike' && p.policyName.toLowerCase().includes('two-wheeler')));
            }
        }
        
        // Define images/icons based on category
        const getImage = (p) => {
            const cat = p.category;
            const name = p.policyName.toLowerCase();
            if (cat === 'Health') return 'assets/health_banner.png';
            if (cat === 'Vehicle') {
                if (name.includes('bike') || name.includes('two-wheeler')) return 'assets/bike_banner.png';
                return 'assets/car_banner.png';
            }
            return 'assets/life_banner.png';
        };

        const getDescription = (p) => {
            if (p.category === 'Health') return `Comprehensive medical coverage including hospitalization, medicine, and critical illness support for ${p.policyName}.`;
            if (p.category === 'Vehicle') return `Robust protection for your vehicle against accidents, theft, and third-party liabilities with ${p.policyName}.`;
            return `Secure your family's financial future and provide lasting peace of mind with the premium ${p.policyName} plan.`;
        };

        if (catalogGrid) {
            catalogGrid.innerHTML = policies.map(p => `
                <div class="policy-card">
                    <div class="policy-card-image" style="background-image: url('${getImage(p)}')">
                        <span class="policy-badge">${p.category}</span>
                    </div>
                    <div class="policy-card-content">
                        <h3>${p.policyName}</h3>
                        <p>${getDescription(p)}</p>
                        <div class="policy-card-metrics">
                            <div class="policy-metric">
                                <label>Premium</label>
                                <span>₹${(p.premiumAmount / 12).toFixed(2)} / mo</span>
                            </div>
                            <div class="policy-metric">
                                <label>Coverage</label>
                                <span>₹${p.coverageAmount.toLocaleString()}</span>
                            </div>
                        </div>
                        ${(currentUser && currentUser._role === 'admin') ? '' : `
                        <div style="display: flex; gap: 0.5rem; width: 100%;">
                            <button class="btn btn-secondary" style="flex: 1; padding: 0.5rem;" onclick="viewPolicyDetails('${p.policyId}')">Details</button>
                            <button class="btn btn-primary" style="flex: 1; padding: 0.5rem;" onclick="enroll('${p.policyId}')">Enroll</button>
                        </div>
                        `}
                    </div>
                </div>
            `).join('');
            return;
        }

        // Fallback for Admin/Public tables if grid not present
        let rows = policies.map(p => {
            const isPublic = !!publicCatBody;
            const isAdmin = currentUser && currentUser._role === 'admin';
            
            return `
                <tr>
                    ${isPublic ? '' : `<td>${p.policyId}</td>`}
                    <td><strong>${p.policyName}</strong></td>
                    <td><span style="background: var(--border); padding: 0.2rem 0.5rem; border-radius: 4px; font-size: 0.8rem;">${p.category}</span></td>
                    <td>₹${(p.premiumAmount / 12).toFixed(2)} / mo</td>
                    <td>₹${p.coverageAmount.toLocaleString()}</td>
                    ${(isPublic || isAdmin) ? '' : `<td><button class="btn btn-secondary text-sm" onclick="enroll('${p.policyId}')">Enroll</button></td>`}
                </tr>
            `;
        }).join('');
        
        if(adminCatBody) adminCatBody.innerHTML = rows;
        if(publicCatBody) publicCatBody.innerHTML = rows;
    } catch (e) { console.error('Failed to load policies', e); }
}

async function loadUserEnrollments() {
    const myEnrollmentsBody = document.getElementById('enrollments-body');
    if (!myEnrollmentsBody || !currentUser) return;
    
    try {
        const res = await fetch(`/api/enrollments?userId=${currentUser.id}`);
        const enrollments = await res.json();
        
        myEnrollmentsBody.innerHTML = enrollments.map(e => `
            <tr>
                <td>${e.policyId}</td>
                <td><strong>${e.policyName}</strong></td>
                <td>${e.installmentsPaid} / ${e.totalInstallments}</td>
                <td>${e.nextDueDate}</td>
                <td><strong>${formatStatus(e.status)}</strong></td>
                <td>
                    <button class="btn btn-secondary text-sm" onclick="viewDocument('certificate', '${e.policyId}')">Certificate</button>
                </td>
            </tr>
        `).join('');

        // Also populate the Claims tab eligibility section
        const eligibleContainer = document.getElementById('claim-eligible-policies');
        if (eligibleContainer) {
            const activeOnly = enrollments.filter(e => e.status === 'ACTIVE');
            if (activeOnly.length === 0) {
                eligibleContainer.innerHTML = '<p class="text-muted">No active policies available for claims. Enroll in a policy and make your first payment to begin.</p>';
            } else {
                eligibleContainer.innerHTML = activeOnly.map(e => `
                    <div style="background: var(--surface); padding: 1.25rem; border-radius: 1rem; border: 1px solid var(--border); display: flex; flex-direction: column; justify-content: space-between;">
                        <div>
                            <span class="text-xs text-muted" style="text-transform: uppercase; font-weight: 700;">${e.policyId}</span>
                            <h4 style="margin: 0.25rem 0 0.5rem 0;">${e.policyName}</h4>
                            <p class="text-sm text-muted">Status: <span class="text-success" style="font-weight: 600;">Active</span></p>
                        </div>
                        <button class="btn btn-primary btn-sm" style="margin-top: 1rem; width: 100%;" onclick="fileClaim('${e.policyId}')">File New Claim</button>
                    </div>
                `).join('');
            }
        }

        // Update Overview Metrics
        const metricPolicies = document.getElementById('metric-policies');
        const metricPremium = document.getElementById('metric-premium');
        if (metricPolicies) metricPolicies.innerText = enrollments.length;
        if (metricPremium) {
            const totalPremium = enrollments.reduce((sum, e) => sum + (e.premiumPaid * e.installmentsPaid), 0);
            metricPremium.innerText = "₹" + totalPremium.toLocaleString(undefined, {minimumFractionDigits: 2, maximumFractionDigits: 2});
        }
    } catch (e) { console.error('Failed to load enrollments', e); }
}

async function loadUserClaims() {
    const myClaimsBody = document.getElementById('claims-body');
    if (!myClaimsBody || !currentUser) return;
    
    try {
        const res = await fetch(`/api/claims?userId=${currentUser.id}`);
        const claimList = await res.json();
        
        myClaimsBody.innerHTML = claimList.map(c => `
            <tr>
                <td>${c.claimId}</td>
                <td>${c.policyId}</td>
                <td>₹${c.claimAmount}</td>
                <td>${c.date}</td>
                <td><strong>${formatStatus(c.status)}</strong></td>
            </tr>
        `).join('');

        // Update Overview Metrics
        const metricClaims = document.getElementById('metric-claims');
        if (metricClaims) {
            const pendingCount = claimList.filter(c => c.status === 'Pending').length;
            metricClaims.innerText = pendingCount;
        }

        // Update Recent Activity
        const recentActivityContainer = document.querySelector('#dashboard-overview div[style*="background: var(--surface)"]');
        if (recentActivityContainer) {
            if (claimList.length > 0) {
                const latest = claimList[claimList.length - 1];
                recentActivityContainer.innerHTML = `
                    <h3 class="mb-2">Recent Activity</h3>
                    <p class="text-muted">You recently claimed ₹${latest.claimAmount} under policy '${latest.policyId}'. It is currently ${formatStatus(latest.status)}.</p>
                `;
            } else {
                recentActivityContainer.innerHTML = `
                    <h3 class="mb-2">Recent Activity</h3>
                    <p class="text-muted">No recent activity. Enroll in a policy or file a claim to see updates here.</p>
                `;
            }
        }
    } catch (e) { console.error('Failed to load claims', e); }
}

async function loadAdminClaims() {
    const adminClaimsBody = document.getElementById('admin-claims-body');
    if (!adminClaimsBody) return;
    
    try {
        let url = '/api/claims';
        if (currentUser && currentUser._role === 'admin') {
            url += `?role=${currentUser.role}`;
        }
        const res = await fetch(url);
        const claimList = await res.json();
        
        // Update Metric
        const claimsMetric = document.getElementById('admin-metric-claims');
        if (claimsMetric) {
            const isSuperAdmin = currentUser.role === 'ALL';
            const pendingCount = claimList.filter(c => {
                const isPending = c.status === 'Pending';
                if (!isSuperAdmin) {
                    // Match by first letter heuristic (V for Vehicle, H for Health, L for Life)
                    return isPending && c.policyId.startsWith(currentUser.role.charAt(0));
                }
                return isPending;
            }).length;
            claimsMetric.innerText = pendingCount;
        }
        
        const filteredClaims = claimList.filter(c => {
            if (currentUser.role !== 'ALL') {
                return c.policyId.startsWith(currentUser.role.charAt(0));
            }
            return true;
        });

        adminClaimsBody.innerHTML = filteredClaims.map(c => `
            <tr>
                <td>${c.claimId}</td>
                <td>${c.userId}</td>
                <td>${c.policyId}</td>
                <td>₹${c.claimAmount}</td>
                <td>${c.date}</td>
                <td><strong>${formatStatus(c.status)}</strong></td>
                <td>
                    ${c.status === 'Pending' ? `
                    <button class="btn btn-primary" style="background:var(--success)" onclick="updateClaimStatus('${c.claimId}', 'Approved')"><i class="fa-solid fa-check"></i></button>
                    <button class="btn btn-primary" style="background:var(--danger)" onclick="updateClaimStatus('${c.claimId}', 'Rejected')"><i class="fa-solid fa-xmark"></i></button>
                    ` : `<span class="text-muted text-sm">Processed</span>`}
                </td>
            </tr>
        `).join('');
    } catch (e) { console.error('Failed to load admin claims', e); }
}

async function loadAdminMetrics() {
    if (!currentUser || currentUser._role !== 'admin') return;

    try {
        // Total Users
        const usersRes = await fetch('/api/users');
        const users = await usersRes.json();
        const userMetric = document.getElementById('admin-metric-users');
        if (userMetric) {
            if (currentUser.role !== 'ALL') {
                userMetric.innerText = 'N/A';
                userMetric.style.color = 'var(--text-muted)';
            } else {
                userMetric.innerText = users.length;
            }
        }

        // Total Policies Sold (Enrollments)
        const enrollRes = await fetch('/api/enrollments');
        const enrollments = await enrollRes.json();
        const policyMetric = document.getElementById('admin-metric-policies');
        if (policyMetric) {
            const count = enrollments.filter(e => {
                if (currentUser.role !== 'ALL') return e.policyType === currentUser.role;
                return true;
            }).length;
            policyMetric.innerText = count;
        }

    } catch (e) { console.error('Failed to load admin metrics', e); }
}

async function showAdminDetails(type) {
    const modal = document.getElementById('admin-details-modal');
    const title = document.getElementById('admin-details-title');
    const content = document.getElementById('admin-details-content');
    if (!modal || !content || !currentUser) return;

    modal.style.display = 'block';
    content.innerHTML = '<p class="text-muted">Loading details...</p>';

    const isSuperAdmin = currentUser.role === 'ALL';
    const adminRole = currentUser.role;

    try {
        if (type === 'users') {
            if (!isSuperAdmin) {
                content.innerHTML = `
                    <div style="text-align: center; padding: 2rem;">
                        <i class="fa-solid fa-lock" style="font-size: 3rem; color: var(--danger); margin-bottom: 1rem;"></i>
                        <h3>Access Restricted</h3>
                        <p class="text-muted">Only the Super Admin can view the full registered user database.</p>
                    </div>
                `;
                title.innerText = 'Access Restricted';
                return;
            }

            title.innerText = 'All Registered Users';
            const res = await fetch('/api/users');
            const users = await res.json();
            
            content.innerHTML = `
                <table>
                    <thead>
                        <tr>
                            <th>User ID</th>
                            <th>Name</th>
                            <th>Age/Gender</th>
                            <th>Phone</th>
                            <th>Wallet Balance</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${users.map(u => `
                            <tr>
                                <td>${u.id}</td>
                                <td><strong>${u.name}</strong><br><span class="text-muted text-sm">@${u.username}</span></td>
                                <td>${u.age} / ${u.gender}</td>
                                <td>${u.phoneNumber}</td>
                                <td>₹${u.walletBalance.toFixed(2)}</td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            `;
        } else if (type === 'claims') {
            title.innerText = isSuperAdmin ? 'All Pending Claims' : `${adminRole} Pending Claims`;
            const res = await fetch('/api/claims');
            const allClaims = await res.json();
            
            // Filter by role if not super admin
            const pending = allClaims.filter(c => {
                const isPending = c.status === 'Pending';
                if (!isSuperAdmin) {
                    // We need to know the category of the policy for this claim
                    // This might require another fetch or the API to include category
                    return isPending && c.policyId.startsWith(adminRole.charAt(0)); 
                    // Note: This prefix check (H, L, V) is a heuristic based on your policy IDs
                }
                return isPending;
            });
            
            if (pending.length === 0) {
                content.innerHTML = `<p class="text-muted">No pending ${isSuperAdmin ? '' : adminRole} claims found.</p>`;
                return;
            }

            content.innerHTML = `
                <table>
                    <thead>
                        <tr>
                            <th>Claim ID</th>
                            <th>User ID</th>
                            <th>Policy ID</th>
                            <th>Amount</th>
                            <th>Date</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${pending.map(c => `
                            <tr>
                                <td>${c.claimId}</td>
                                <td>${c.userId}</td>
                                <td>${c.policyId}</td>
                                <td>₹${c.claimAmount}</td>
                                <td>${c.date}</td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            `;
        } else if (type === 'policies') {
            title.innerText = isSuperAdmin ? 'Global Enrollment Status' : `${adminRole} Policy Sales`;
            const res = await fetch('/api/enrollments');
            const enrollments = await res.json();
            
            // Filter by role
            const filtered = enrollments.filter(e => {
                if (!isSuperAdmin) return e.policyType === adminRole;
                return true;
            });

            if (filtered.length === 0) {
                content.innerHTML = `<p class="text-muted">No ${isSuperAdmin ? '' : adminRole} policies sold yet.</p>`;
                return;
            }
            
            content.innerHTML = `
                <table>
                    <thead>
                        <tr>
                            <th>User</th>
                            <th>Policy</th>
                            <th>Paid (Months)</th>
                            <th>Total Paid</th>
                            <th>Next Due</th>
                            <th>Status</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${filtered.map(e => `
                            <tr>
                                <td><strong>${e.user.name}</strong><br><span class="text-muted text-sm">${e.user.id}</span></td>
                                <td><strong>${e.policyName}</strong><br><span class="text-muted text-sm">${e.policyId}</span></td>
                                <td>${e.installmentsPaid} / ${e.totalInstallments}</td>
                                <td>₹${(e.installmentsPaid * e.premiumPaid).toLocaleString()}</td>
                                <td>${e.nextDueDate || 'Fully Paid'}</td>
                                <td><strong>${formatStatus(e.status)}</strong></td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            `;
        }
    } catch (e) {
        content.innerHTML = '<p style="color:var(--danger)">Error loading details: ' + e.message + '</p>';
    }
}

function formatStatus(status) {
    if(status === 'Approved') return '<span style="color:var(--success)">Approved</span>';
    if(status === 'Rejected') return '<span style="color:var(--danger)">Rejected</span>';
    return '<span style="color:var(--warning)">Pending</span>';
}

// --- Action Triggers (Saves to DB) ---

async function enroll(policyId) {
    if (!confirm("Are you sure you want to enroll? You will be charged for the first monthly installment now, and then monthly thereafter.")) return;
    try {
        const res = await fetch('/api/enrollments', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId: currentUser.id, policyId: policyId })
        });
        const data = await res.json();
        
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Enrollment failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}

async function fileClaim(pid) {
    if (!pid) return;
    let amt = prompt(`File claim for policy ${pid}.\nEnter Claim Amount (₹):`);
    if(!amt || isNaN(amt)) return;
    
    try {
        const res = await fetch('/api/claims', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId: currentUser.id, policyId: pid, amount: amt })
        });
        const data = await res.json();
        
        if (data.success) {
            showNotification(data.message);
            await refreshDashboard();
            // Automatically switch to Claims tab to see the history
            const claimsTab = document.querySelector('.sidebar-item[data-target="my-claims"]');
            if (claimsTab) switchSection('my-claims', claimsTab);
        } else {
            showNotification("Claim failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}

// Deprecated in favor of policy-specific filing
async function showFileClaimModal() {
    showNotification("Please select a policy from the list to file a claim.", "warning");
}

async function updateClaimStatus(claimId, newStatus) {
    try {
        const res = await fetch(`/api/claims/${claimId}/status`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status: newStatus })
        });
        const data = await res.json();
        
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Update failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}

async function addFunds() {
    let amt = document.getElementById('topup-amount').value;
    if(!amt) return showNotification("Enter an amount!", 'warning');

    try {
        const res = await fetch(`/api/users/${currentUser.id}/wallet/topup`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ amount: amt })
        });
        const data = await res.json();
        
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Topup failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Topup failed: " + e.message, 'error'); }
}

async function viewDocument(docType, policyId = null) {
    if (!currentUser) return;
    try {
        let url = `/api/documents/${docType}?userId=${currentUser.id}`;
        if (policyId) url += `&policyId=${policyId}`;
        
        const res = await fetch(url);
        const data = await res.json();
        
        if (data.success) {
            document.getElementById('document-modal-title').innerText = docType.toUpperCase() + " DOCUMENT";
            document.getElementById('document-modal-content').innerText = data.content;
            document.getElementById('document-modal').style.display = 'block';
        } else {
            showNotification(data.message || "Could not load document.", 'error');
        }
    } catch (e) {
        showNotification("Error connecting to server.", 'error');
    }
}

function closeDocumentModal() {
    document.getElementById('document-modal').style.display = 'none';
}

window.loadedPolicies = [];

function viewPolicyDetails(policyId) {
    const p = window.loadedPolicies.find(pol => pol.policyId === policyId);
    if (!p) return;
    
    const getImage = (pol) => {
        const cat = pol.category;
        const name = pol.policyName.toLowerCase();
        if (cat === 'Health') return 'assets/health_banner.png';
        if (cat === 'Vehicle') {
            if (name.includes('bike') || name.includes('two-wheeler')) return 'assets/bike_banner.png';
            return 'assets/car_banner.png';
        }
        return 'assets/life_banner.png';
    };
    
    document.getElementById('policy-details-image').style.backgroundImage = `url('${getImage(p)}')`;
    document.getElementById('policy-details-category').innerText = p.category;
    document.getElementById('policy-details-name').innerText = p.policyName;
    
    const getDescription = (pol) => {
        if (pol.category === 'Health') return `Comprehensive medical coverage including hospitalization, medicine, and critical illness support for ${pol.policyName}. Enjoy a hassle-free claims process and wide network of hospitals.`;
        if (pol.category === 'Vehicle') return `Robust protection for your vehicle against accidents, theft, and third-party liabilities with ${pol.policyName}. Quick claim settlements and optional roadside assistance.`;
        return `Secure your family's financial future and provide lasting peace of mind with the premium ${pol.policyName} plan. Builds cash value over time.`;
    };
    
    document.getElementById('policy-details-desc').innerText = getDescription(p);
    document.getElementById('policy-details-premium').innerText = `₹${(p.premiumAmount / 12).toFixed(2)}`;
    document.getElementById('policy-details-coverage').innerText = `₹${p.coverageAmount.toLocaleString()}`;
    
    const enrollBtn = document.getElementById('policy-details-enroll-btn');
    enrollBtn.onclick = () => {
        if (!currentUser) {
            window.location.href = 'auth.html';
            return;
        }
        closePolicyDetailsModal();
        enroll(p.policyId);
    };
    
    document.getElementById('policy-details-modal').style.display = 'block';
}

function closePolicyDetailsModal() {
    document.getElementById('policy-details-modal').style.display = 'none';
}

async function exportAdminReport(type) {
    try {
        const role = currentUser.role || 'ALL';
        const res = await fetch(`/api/documents/admin/${type}-report?adminRole=${role}`);
        const data = await res.json();
        if (data.success) {
            const blob = new Blob([data.content], { type: 'text/csv' });
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.setAttribute('hidden', '');
            a.setAttribute('href', url);
            a.setAttribute('download', data.filename);
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            showNotification('Report downloaded successfully!');
        } else {
            showNotification(data.message || 'Failed to export report', 'error');
        }
    } catch (e) {
        showNotification('Error connecting to server', 'error');
    }
}

async function requestPolicy(e) {
    e.preventDefault();
    if (!currentUser || currentUser._role !== 'admin') return;
    
    const type = document.getElementById('ap-type').value;
    const policyId = document.getElementById('ap-id').value;
    const policyName = document.getElementById('ap-name').value;
    const premium = document.getElementById('ap-premium').value;
    const coverage = document.getElementById('ap-coverage').value;
    
    try {
        const res = await fetch('/api/policies/request', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ 
                role: currentUser.role, 
                type, policyId, policyName, premium, coverage 
            })
        });
        const data = await res.json();
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}

async function loadPendingPolicies() {
    const pendingBody = document.getElementById('pending-policies-body');
    if (!pendingBody || !currentUser || currentUser.role !== 'ALL') return;
    
    try {
        const res = await fetch('/api/policies/pending');
        const policies = await res.json();
        
        pendingBody.innerHTML = policies.map(p => `
            <tr>
                <td>${p.policyId}</td>
                <td><strong>${p.policyName}</strong></td>
                <td><span style="background: var(--border); padding: 0.2rem 0.5rem; border-radius: 4px; font-size: 0.8rem;">${p.category}</span></td>
                <td>₹${p.premiumAmount}</td>
                <td>₹${p.coverageAmount}</td>
                <td>
                    <button class="btn btn-primary" style="background:var(--success)" onclick="updatePendingPolicyStatus('${p.policyId}', 'Approved')"><i class="fa-solid fa-check"></i></button>
                    <button class="btn btn-primary" style="background:var(--danger)" onclick="updatePendingPolicyStatus('${p.policyId}', 'Rejected')"><i class="fa-solid fa-xmark"></i></button>
                </td>
            </tr>
        `).join('');
    } catch (e) { console.error('Failed to load pending policies', e); }
}

async function updatePendingPolicyStatus(policyId, status) {
    try {
        const res = await fetch(`/api/policies/pending/${policyId}/status`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status })
        });
        const data = await res.json();
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Update failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}

async function loadUserBills() {
    const billsList = document.getElementById('pending-bills-list');
    if (!billsList || !currentUser) return;

    try {
        const res = await fetch(`/api/enrollments/bills?userId=${currentUser.id}`);
        const bills = await res.json();
        const pending = bills.filter(b => b.status === 'PENDING');

        if (pending.length === 0) {
            billsList.innerHTML = '<p class="text-muted">No pending payments.</p>';
            return;
        }

        billsList.innerHTML = pending.map(b => `
            <div style="background: var(--background); padding: 1rem; border-radius: 0.5rem; border: 1px solid var(--border); margin-bottom: 1rem;">
                <div style="display: flex; justify-content: space-between; align-items: center;">
                    <div>
                        <h4 style="margin-bottom: 0.25rem;">${b.policyName}</h4>
                        <p class="text-muted text-sm">Due Date: ${b.dueDate} | Type: ${b.type}</p>
                        <p style="color: var(--primary); font-weight: 600; margin-top: 0.25rem;">₹${b.amount.toFixed(2)}</p>
                    </div>
                    <div style="display: flex; gap: 0.5rem;">
                        ${(function() {
                            const dueDate = new Date(b.dueDate);
                            const now = new Date();
                            const diffDays = Math.ceil((dueDate - now) / (1000 * 60 * 60 * 24));
                            
                            if (diffDays > 14) {
                                return `
                                    <div style="text-align: right;">
                                        <span class="text-success" style="font-weight: 600; display: block; margin-bottom: 0.25rem;"><i class="fa-solid fa-circle-check"></i> Paid for this month</span>
                                        <span class="text-muted text-sm">Next payment due: ${b.dueDate}</span>
                                    </div>
                                `;
                            } else {
                                return `<button class="btn btn-primary btn-sm" onclick="payBill('${b.billId}')">Pay Month</button>`;
                            }
                        })()}
                    </div>
                </div>
            </div>
        `).join('');
    } catch (e) { console.error('Failed to load bills', e); }
}

async function payBill(billId) {
    const btn = event.target;
    if (btn && btn.tagName === 'BUTTON') {
        btn.disabled = true;
        btn.innerText = "Processing...";
    }
    
    try {
        const res = await fetch('/api/enrollments/pay-bill', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ billId })
        });
        const data = await res.json();
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Payment failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}

async function payAll(policyId) {
    try {
        const res = await fetch('/api/enrollments/pay-all', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId: currentUser.id, policyId })
        });
        const data = await res.json();
        if (data.success) {
            showNotification(data.message);
            refreshDashboard();
        } else {
            showNotification("Advance payment failed: " + data.message, 'error');
        }
    } catch (e) { showNotification("Error connecting to server.", 'error'); }
}
