package com.autorepar.dao;

import com.autorepar.model.Usuario;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAO {

    public Usuario login(String email, String password) {
        String sql = "SELECT * FROM Usuario WHERE email = ? AND password = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, email);
            ps.setString(2, password);
            
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                Usuario u = new Usuario();
                u.setId(rs.getInt("id_usuario"));
                u.setNombre(rs.getString("nombre"));
                u.setEmail(rs.getString("email"));
                u.setRol(rs.getString("rol"));
                return u;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Usuario> listarMecanicos() {
        List<Usuario> mecanicos = new ArrayList<>();
        String sql = "SELECT * FROM Usuario WHERE rol = 'MECANICO'";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                Usuario u = new Usuario();
                u.setId(rs.getInt("id_usuario"));
                u.setNombre(rs.getString("nombre"));
                u.setEmail(rs.getString("email"));
                u.setRol(rs.getString("rol"));
                mecanicos.add(u);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return mecanicos;
    }

    public Usuario obtenerPorId(int id) {
        String sql = "SELECT * FROM Usuario WHERE id_usuario = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                Usuario u = new Usuario();
                u.setId(rs.getInt("id_usuario"));
                u.setNombre(rs.getString("nombre"));
                u.setEmail(rs.getString("email"));
                u.setRol(rs.getString("rol"));
                return u;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean insertar(Usuario usuario) {
        String sql = "INSERT INTO Usuario (nombre, email, password, rol) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            ps.setString(1, usuario.getNombre());
            ps.setString(2, usuario.getEmail());
            ps.setString(3, usuario.getPassword());
            ps.setString(4, usuario.getRol());
            
            int affected = ps.executeUpdate();
            if (affected > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    usuario.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    public boolean actualizar(Usuario usuario) {
        Connection conn = null;
        PreparedStatement ps = null;
        
        try {
            conn = DBConnection.getConnection();
            
            // Verificar si el email existe en otro usuario
            if (emailExisteEnOtroUsuario(conn, usuario.getEmail(), usuario.getId())) {
                System.out.println("❌ El email " + usuario.getEmail() + " ya está usado por otro usuario");
                return false;
            }
            
            String sql;
            if (usuario.getPassword() != null && !usuario.getPassword().isEmpty()) {
                sql = "UPDATE Usuario SET nombre=?, email=?, password=?, rol=? WHERE id_usuario=?";
                ps = conn.prepareStatement(sql);
                ps.setString(1, usuario.getNombre());
                ps.setString(2, usuario.getEmail());
                ps.setString(3, usuario.getPassword());
                ps.setString(4, usuario.getRol());
                ps.setInt(5, usuario.getId());
            } else {
                sql = "UPDATE Usuario SET nombre=?, email=?, rol=? WHERE id_usuario=?";
                ps = conn.prepareStatement(sql);
                ps.setString(1, usuario.getNombre());
                ps.setString(2, usuario.getEmail());
                ps.setString(3, usuario.getRol());
                ps.setInt(4, usuario.getId());
            }
            
            int resultado = ps.executeUpdate();
            System.out.println("✅ Usuario actualizado: " + resultado + " fila(s)");
            return resultado > 0;
            
        } catch (SQLException e) {
            System.out.println("❌ Error en actualización: " + e.getMessage());
            e.printStackTrace();
            return false;
        } finally {
            // Cerrar solo el PreparedStatement, no la conexión global
            try {
                if (ps != null) ps.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    private boolean emailExisteEnOtroUsuario(Connection conn, String email, int idUsuarioActual) {
        String sql = "SELECT COUNT(*) FROM Usuario WHERE email = ? AND id_usuario != ?";
        
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, idUsuarioActual);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    public boolean eliminar(int id) {
        Connection conn = null;
        PreparedStatement psCitas = null;
        PreparedStatement psServicios = null;
        PreparedStatement psUsuario = null;
        
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            
            String sqlCitas = "DELETE FROM Cita WHERE mecanico_id = ?";
            psCitas = conn.prepareStatement(sqlCitas);
            psCitas.setInt(1, id);
            psCitas.executeUpdate();
            
            String sqlServicios = "DELETE FROM Servicio WHERE mecanico_id = ?";
            psServicios = conn.prepareStatement(sqlServicios);
            psServicios.setInt(1, id);
            psServicios.executeUpdate();
            
            String sqlUsuario = "DELETE FROM Usuario WHERE id_usuario = ?";
            psUsuario = conn.prepareStatement(sqlUsuario);
            psUsuario.setInt(1, id);
            int resultado = psUsuario.executeUpdate();
            
            conn.commit();
            return resultado > 0;
            
        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            return false;
        } finally {
            try {
                if (psCitas != null) psCitas.close();
                if (psServicios != null) psServicios.close();
                if (psUsuario != null) psUsuario.close();
                if (conn != null) conn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    public List<Usuario> listarTodos() {
        List<Usuario> usuarios = new ArrayList<>();
        String sql = "SELECT * FROM Usuario ORDER BY id_usuario";
        
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Usuario u = new Usuario();
                u.setId(rs.getInt("id_usuario"));
                u.setNombre(rs.getString("nombre"));
                u.setEmail(rs.getString("email"));
                u.setRol(rs.getString("rol"));
                usuarios.add(u);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return usuarios;
    }
    
    public boolean emailExiste(String email) {
        String sql = "SELECT COUNT(*) FROM Usuario WHERE email = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}